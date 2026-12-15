package com.intovey.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.intovey.app.core.data.Backup
import com.intovey.app.core.data.KelivoImporter
import com.intovey.app.core.data.Repo
import com.intovey.app.core.llm.ChatProvider
import com.intovey.app.core.llm.FakeProvider
import com.intovey.app.core.llm.OpenAiProvider
import com.intovey.app.core.model.CompressPreset
import com.intovey.app.core.model.Conversation
import com.intovey.app.core.model.DEFAULT_PERSONA
import com.intovey.app.core.model.INSPIRATION_PROMPT
import com.intovey.app.core.model.Message
import com.intovey.app.core.model.Persona
import com.intovey.app.core.model.PresetModel
import com.intovey.app.core.model.Provider
import com.intovey.app.core.model.ProviderConfig
import com.intovey.app.core.model.Settings
import com.intovey.app.core.model.Summary
import com.intovey.app.core.model.THRESHOLD_MAX
import com.intovey.app.core.model.THRESHOLD_MIN
import com.intovey.app.core.model.newModelId
import com.intovey.app.core.model.newProviderId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repo(app)
    private val fake = FakeProvider()
    private val remote = OpenAiProvider()

    var settings by mutableStateOf(Settings())
        private set
    var conversations by mutableStateOf<List<Conversation>>(emptyList())
        private set
    var activeConversationId by mutableStateOf("")
        private set
    var messages by mutableStateOf<List<Message>>(emptyList())
        private set
    var summaries by mutableStateOf<List<Summary>>(emptyList())
        private set
    var streamingText by mutableStateOf("")
        private set

    /** 正在流式显示的思考内容 */
    var streamingReasoning by mutableStateOf("")
        private set

    /** 刚加进来的那条消息 id，用来只给它播入场动画 */
    var lastAddedMessageId by mutableLongStateOf(-1L)
        private set
    var isStreaming by mutableStateOf(false)
        private set
    var errorText by mutableStateOf<String?>(null)
        private set

    /** 灵感回复：AI 猜用户接下来会说什么 */
    var inspirations by mutableStateOf<List<String>>(emptyList())
        private set
    var generatingInspirations by mutableStateOf(false)
        private set

    /** 输入框草稿（按对话保存，切页面回来还在） */
    private val drafts = mutableMapOf<String, String>()
    var draft by mutableStateOf("")
        private set

    /** 当前上下文（人设 + 摘要 + 未压缩消息）的估算 token */
    var contextTokens by mutableIntStateOf(0)
        private set
    var compressing by mutableStateOf(false)
        private set

    /** 备份 / 导入进行中 */
    var dataBusy by mutableStateOf(false)
        private set
    var dataNotice by mutableStateOf<String?>(null)
        private set

    private var job: Job? = null
    private var compressJob: Job? = null
    private var nextId = 1L
    private var nextSummaryId = 1L

    val activeConversation: Conversation?
        get() = conversations.firstOrNull { it.id == activeConversationId }

    val activePersona: Persona
        get() = activeConversation?.let { settings.persona(it.personaId) } ?: settings.activePersona()

    init {
        settings = repo.loadSettings()
        remote.sessionId = settings.sessionId

        var list = repo.loadConversations()
        if (list.isEmpty()) {
            val persona = settings.activePersona()
            val now = System.currentTimeMillis()
            val conv = Conversation(
                id = repo.newId(),
                personaId = persona.id,
                title = "新的对话",
                createdAt = now,
                updatedAt = now,
            )
            list = listOf(conv)
            repo.saveConversations(list)
        }
        conversations = list
        openConversation(list.first().id)
    }

    fun clearDataNotice() {
        dataNotice = null
    }

    // ---------- 备份 / 导入 ----------

    fun backupTo(uri: android.net.Uri) {
        if (dataBusy) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            dataBusy = true
            dataNotice = null
            try {
                val n = Backup.export(getApplication(), repo.rootDir(), uri)
                dataNotice = "备份完成，共 $n 个文件"
            } catch (t: Throwable) {
                dataNotice = "备份失败：${t.message ?: "未知错误"}"
            } finally {
                dataBusy = false
            }
        }
    }

    fun restoreFrom(uri: android.net.Uri, merge: Boolean) {
        if (dataBusy) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            dataBusy = true
            dataNotice = null
            try {
                if (merge) {
                    val bundle = Backup.readBundle(getApplication(), uri)
                    if (bundle == null) {
                        dataNotice = "这不是 IntoVey 的备份文件"
                    } else {
                        val added = mergeBundle(bundle)
                        dataNotice = "已合并导入 $added 个对话"
                    }
                } else {
                    val ok = Backup.restore(getApplication(), repo.rootDir(), uri)
                    if (ok) {
                        reloadAll()
                        dataNotice = "恢复完成（覆盖）"
                    } else {
                        dataNotice = "这不是 IntoVey 的备份文件"
                    }
                }
            } catch (t: Throwable) {
                dataNotice = "恢复失败：${t.message ?: "未知错误"}"
            } finally {
                dataBusy = false
            }
        }
    }

    /** 合并：角色换新 id，对话换新 id，图片按文件名补进来；返回新增对话数 */
    private fun mergeBundle(bundle: Backup.Bundle): Int {
        val imgDir = java.io.File(repo.rootDir(), "images").apply { mkdirs() }
        bundle.imagesDir.listFiles()?.forEach { f ->
            runCatching { f.copyTo(java.io.File(imgDir, f.name), overwrite = true) }
        }

        val idMap = HashMap<String, String>()
        val newPersonas = bundle.personas.map { p ->
            val nid = "p-" + UUID.randomUUID().toString().take(8)
            idMap[p.id] = nid
            p.copy(id = nid)
        }
        settings = settings.copy(personas = settings.personas + newPersonas)
        repo.saveSettings(settings)

        val fallbackPersona = settings.activePersona().id
        var list = repo.loadConversations()
        bundle.conversations.forEach { c ->
            val nid = repo.newId()
            val conv = c.copy(
                id = nid,
                personaId = idMap[c.personaId] ?: fallbackPersona,
                activeSummaryId = -1L,
            )
            val msgs = (bundle.messages[c.id] ?: emptyList())
                .mapIndexed { i, m -> m.copy(id = i + 1L) }
            repo.saveMessages(nid, msgs)
            list = list + conv
        }
        repo.saveConversations(list)
        conversations = repo.loadConversations().sortedByDescending { it.updatedAt }
        return bundle.conversations.size
    }

    fun importKelivo(uri: android.net.Uri, replace: Boolean) {
        if (dataBusy) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            dataBusy = true
            dataNotice = null
            try {
                val data = KelivoImporter.read(getApplication(), uri, repo)
                if (data.conversations.isEmpty()) {
                    dataNotice = "这个包里没有可导入的对话"
                    return@launch
                }
                if (replace) {
                    conversations.forEach { repo.deleteConversation(it.id) }
                    repo.saveConversations(emptyList())
                    settings = settings.copy(
                        personas = data.personas,
                        activePersonaId = data.personas.first().id,
                    )
                } else {
                    settings = settings.copy(
                        personas = settings.personas + data.personas,
                        activePersonaId = data.personas.firstOrNull()?.id ?: settings.activePersonaId,
                    )
                }
                repo.saveSettings(settings)

                conversations = (if (replace) emptyList() else repo.loadConversations()) +
                    data.conversations
                conversations = conversations.sortedByDescending { it.updatedAt }
                repo.saveConversations(conversations)
                data.messages.forEach { (convId, list) -> repo.saveMessages(convId, list) }

                openConversation(data.conversations.first().id)
                val mode = if (replace) "覆盖导入" else "合并导入"
                dataNotice = "${mode}完成：${data.personas.size} 个角色、${data.conversations.size} 个对话、" +
                    "${data.messageCount} 条消息、头像 ${data.avatarsApplied} 张、背景 ${data.backgroundsApplied} 张" +
                    if (data.mediaFiles == 0) "（备份包里没找到图片文件）" else ""
            } catch (t: Throwable) {
                dataNotice = "Kelivo 导入失败：${t.message ?: "未知错误"}"
            } finally {
                dataBusy = false
            }
        }
    }

    /** 整份重载（恢复备份后调用） */
    fun reloadAll() {
        cancelRunning()
        settings = repo.loadSettings()
        remote.sessionId = settings.sessionId
        var list = repo.loadConversations()
        if (list.isEmpty()) {
            val persona = settings.activePersona()
            val now = System.currentTimeMillis()
            val conv = Conversation(
                id = repo.newId(),
                personaId = persona.id,
                title = "新的对话",
                createdAt = now,
                updatedAt = now,
            )
            list = listOf(conv)
            repo.saveConversations(list)
        }
        conversations = list
        drafts.clear()
        openConversation(list.first().id)
    }

    fun conversationsOf(personaId: String): List<Conversation> =
        conversations.filter { it.personaId == personaId }.sortedByDescending { it.updatedAt }

    fun openConversation(id: String) {
        if (conversations.none { it.id == id }) return
        cancelRunning()
        activeConversationId = id
        messages = repo.loadMessages(id)
        summaries = repo.loadSummaries(id)
        draft = drafts[id].orEmpty()
        nextId = maxOf(1L, (messages.maxOfOrNull { it.id } ?: 0L) + 1)
        nextSummaryId = maxOf(1L, (summaries.maxOfOrNull { it.id } ?: 0L) + 1)
        errorText = null
        refreshTokens()
    }

    fun createConversation(personaId: String) {
        val persona = settings.persona(personaId) ?: settings.activePersona()
        val now = System.currentTimeMillis()
        val conv = Conversation(
            id = repo.newId(),
            personaId = persona.id,
            title = "新的对话",
            createdAt = now,
            updatedAt = now,
        )
        conversations = listOf(conv) + conversations
        repo.saveConversations(conversations)
        openConversation(conv.id)
    }

    fun renameConversation(id: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        conversations = conversations.map { if (it.id == id) it.copy(title = clean) else it }
        repo.saveConversations(conversations)
    }

    fun deleteConversation(id: String) {
        repo.deleteConversation(id)
        val remaining = conversations.filterNot { it.id == id }
        conversations = remaining
        if (remaining.isEmpty()) {
            repo.saveConversations(emptyList())
            createConversation(settings.activePersona().id)
            return
        }
        repo.saveConversations(remaining)
        if (activeConversationId == id) openConversation(remaining.first().id)
    }

    private fun cancelRunning() {
        job?.cancel()
        compressJob?.cancel()
        isStreaming = false
        compressing = false
        streamingText = ""
    }

    // ---------- 发送 / 编辑 ----------

    fun send(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || isStreaming) return
        errorText = null
        cancelInspirations()
        clearDraft()
        append(Message(nextId++, "user", text, System.currentTimeMillis()))
        autoTitle(text)
        refreshTokens()
        launchReply()
    }

    fun regenerate(messageId: Long) {
        if (isStreaming) return
        if (!ensureEditable(messageId)) return
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        errorText = null
        messages = messages.take(index)
        repo.saveMessages(activeConversationId, messages)
        refreshTokens()
        launchReply()
    }

    fun editUserMessageAndResend(messageId: Long, newText: String) {
        val text = newText.trim()
        if (text.isEmpty() || isStreaming) return
        if (!ensureEditable(messageId)) return
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        errorText = null
        val edited = messages[index].copy(text = text, ts = System.currentTimeMillis(), error = false)
        messages = messages.take(index) + edited
        repo.saveMessages(activeConversationId, messages)
        refreshTokens()
        launchReply()
    }

    fun editAssistantMessage(messageId: Long, newText: String) {
        val text = newText.trim()
        if (text.isEmpty()) return
        if (!ensureEditable(messageId)) return
        messages = messages.map { if (it.id == messageId) it.copy(text = text, error = false) else it }
        repo.saveMessages(activeConversationId, messages)
        refreshTokens()
    }

    /** 删除一条消息；删掉之后它就不再进入上下文 */
    fun deleteMessage(messageId: Long) {
        if (messages.none { it.id == messageId }) return
        messages = messages.filterNot { it.id == messageId }
        repo.saveMessages(activeConversationId, messages)
        refreshTokens()
    }

    /** 批量删除勾选的消息 */
    fun deleteMessages(ids: Set<Long>) {
        if (ids.isEmpty()) return
        messages = messages.filterNot { it.id in ids }
        repo.saveMessages(activeConversationId, messages)
        refreshTokens()
    }

    private fun ensureEditable(id: Long): Boolean {
        val cut = cutoffMessageId()
        if (id <= cut) {
            errorText = "这条已经压进摘要了，先在记忆页换一条更早的摘要"
            return false
        }
        return true
    }

    fun stop() {
        job?.cancel()
    }

    // ---------- 灵感回复 ----------

    private var inspirationJob: Job? = null

    fun generateInspirations() {
        if (generatingInspirations) return
        val active = settings.modelFor(activeConversation)
        val profile = active.toConfig()
        val provider: ChatProvider = if (profile.isFake) fake else remote
        val history = activeHistory().takeLast(12)
        if (history.none { it.role == "assistant" }) {
            errorText = "等她说一句，再让 AI 猜你要说什么"
            return
        }
        errorText = null
        inspirations = emptyList()
        generatingInspirations = true

        if (profile.isFake) {
            inspirations = listOf("嗯，然后呢？", "你别闹了。", "说点正经的。")
            generatingInspirations = false
            return
        }

        inspirationJob = viewModelScope.launch {
            val sb = StringBuilder()
            try {                // 关键：不要把历史当成「assistant 继续说话」的上下文，
                // 而是压成一段带「我 / 她」标签的文本，让模型没有角色惯性
                val personaName = activePersona.name.ifBlank { "对方" }
                val transcript = history.joinToString("\n") { m ->
                    val who = if (m.role == "user") "我" else personaName
                    "$who：${m.text}"
                }
                val ask = buildString {
                    appendLine("【聊天记录】")
                    appendLine(transcript)
                    appendLine()
                    append("请写出「我」接下来可能发的 3 条消息。")
                }
                provider.stream(
                    profile,
                    INSPIRATION_PROMPT,
                    listOf(Message(0, "user", ask, System.currentTimeMillis())),
                    "off",
                    active.model.thinkingFormat,
                ).collect { chunk -> if (!chunk.reasoning) sb.append(chunk.text) }
                val parsed = parseInspirations(sb.toString())
                inspirations = parsed.take(3)
                if (inspirations.isEmpty()) errorText = "没猜出来，再点一次试试"
            } catch (e: CancellationException) {
                // 用户点叉取消：不提示错误
                throw e
            } catch (t: Throwable) {
                errorText = t.message?.takeIf { it.isNotBlank() } ?: "灵感回复生成失败"
            } finally {
                generatingInspirations = false
            }
        }
    }

    fun clearInspirations() {
        inspirations = emptyList()
    }

    /** 点叉 / 点空白：连同正在跑的请求一起取消 */
    fun cancelInspirations() {
        inspirationJob?.cancel()
        inspirationJob = null
        generatingInspirations = false
        inspirations = emptyList()
    }

    fun updateDraft(text: String) {
        draft = text
        if (activeConversationId.isNotBlank()) drafts[activeConversationId] = text
    }

    fun clearDraft() {
        draft = ""
        if (activeConversationId.isNotBlank()) drafts[activeConversationId] = ""
    }

    private fun parseInspirations(raw: String): List<String> {
        return raw.split('\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { line ->
                line.removePrefix("-").removePrefix("•").trim()
                    .replace(Regex("^\\d+[.、)）]\\s*"), "")
                    .removePrefix("我：").removePrefix("用户：").removePrefix("我:")
                    .trim()
                    .trim('"', '“', '”', '「', '」', '『', '』')
                    .trim()
            }
            .filter { it.length in 2..120 }
            .distinct()
    }

    private fun autoTitle(firstText: String) {
        val conv = activeConversation ?: return
        if (conv.title != "新的对话") return
        renameConversation(conv.id, firstText.replace("\n", " ").take(14).trim())
    }

    private fun launchReply() {
        val active = settings.modelFor(activeConversation)
        val profile = active.toConfig()
        val provider: ChatProvider = if (profile.isFake) fake else remote
        val persona = activePersona
        val history = activeHistory().takeLast(30)
        val system = systemPrompt()
        val thinking = activeConversation?.thinking ?: "auto"
        val thinkingFormat = active.model.thinkingFormat
        // 思考档位是「关闭」时不收思考内容：有些端点即使不发参数也会回 reasoning_content
        val collectReasoning = thinking != "off"

        streamingText = ""
        streamingReasoning = ""
        isStreaming = true

        job = viewModelScope.launch {
            val sb = StringBuilder()
            val rsb = StringBuilder()
            var reasoningStartedAt = 0L
            var reasoningMs = 0L
            fun finish() {
                if (sb.isNotBlank()) {
                    append(
                        Message(
                            nextId++, "assistant", sb.toString(), System.currentTimeMillis(),
                            reasoning = rsb.toString(),
                            reasoningMs = reasoningMs,
                        ),
                        animate = false,
                    )
                }
            }
            try {
                provider.stream(profile, system, history, thinking, thinkingFormat).collect { chunk ->
                    if (chunk.reasoning) {
                        if (!collectReasoning) return@collect
                        if (reasoningStartedAt == 0L) reasoningStartedAt = System.currentTimeMillis()
                        rsb.append(chunk.text)
                        streamingReasoning = rsb.toString()
                    } else {
                        if (reasoningStartedAt > 0L && reasoningMs == 0L) {
                            reasoningMs = System.currentTimeMillis() - reasoningStartedAt
                        }
                        sb.append(chunk.text)
                        streamingText = sb.toString()
                    }
                }
                finish()
            } catch (e: CancellationException) {
                finish()
                throw e
            } catch (t: Throwable) {
                val msg = t.message?.takeIf { it.isNotBlank() } ?: "请求失败"
                errorText = msg
                append(Message(nextId++, "assistant", msg, System.currentTimeMillis(), error = true))
            } finally {
                isStreaming = false
                streamingText = ""
                streamingReasoning = ""
                refreshTokens()
                maybeAutoCompress()
            }
        }
    }

    private fun append(msg: Message, animate: Boolean = true) {
        messages = messages + msg
        // 流式结束后落盘的那条不播入场动画：内容已经在屏幕上了，再播会闪一下
        lastAddedMessageId = if (animate) msg.id else -1L
        repo.saveMessages(activeConversationId, messages)
        val now = System.currentTimeMillis()
        conversations = conversations.map {
            if (it.id == activeConversationId) it.copy(updatedAt = now) else it
        }
        repo.saveConversations(conversations)
    }

    // ---------- 记忆 / 压缩 ----------

    fun compressNow() = compress(auto = false)

    fun activateSummary(id: Long) {
        setActiveSummaryId(id)
        refreshTokens()
    }

    fun renameSummary(id: Long, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        summaries = summaries.map { if (it.id == id) it.copy(title = clean) else it }
        repo.saveSummaries(activeConversationId, summaries)
    }

    fun deleteSummary(id: Long) {
        val index = summaries.indexOfFirst { it.id == id }
        if (index < 0) return
        val wasActive = (activeConversation?.activeSummaryId ?: -1L) == id
        val remaining = summaries.filterNot { it.id == id }
        summaries = remaining
        repo.saveSummaries(activeConversationId, remaining)
        if (wasActive || remaining.none { it.id == activeConversation?.activeSummaryId }) {
            // 删掉正在用的那条：自动退回到它的上一条（没有就是最新一条）
            val fallback = remaining.getOrNull(index - 1)?.id ?: -1L
            setActiveSummaryId(fallback)
        }
        refreshTokens()
    }

    private fun setActiveSummaryId(id: Long) {
        val convId = activeConversationId
        conversations = conversations.map { if (it.id == convId) it.copy(activeSummaryId = id) else it }
        repo.saveConversations(conversations)
    }

    fun updateSummaryText(id: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        summaries = summaries.map { if (it.id == id) it.copy(text = trimmed) else it }
        repo.saveSummaries(activeConversationId, summaries)
        refreshTokens()
    }

    fun clearConversationMemory() {
        cancelRunning()
        messages = emptyList()
        summaries = emptyList()
        repo.saveMessages(activeConversationId, emptyList())
        repo.saveSummaries(activeConversationId, emptyList())
        nextId = 1L
        nextSummaryId = 1L
        refreshTokens()
    }

    fun setAutoCompress(enabled: Boolean) {
        updateSettings(settings.copy(autoCompress = enabled))
    }

    fun setThreshold(tokens: Int) {
        updateSettings(settings.copy(compressThreshold = tokens.coerceIn(THRESHOLD_MIN, THRESHOLD_MAX)))
    }

    fun setKeepRounds(rounds: Int) {
        updateSettings(settings.copy(compressKeepRounds = rounds.coerceIn(0, 10)))
    }

    fun setCompressPresetActive(id: String) {
        if (settings.compressPresets.none { it.id == id }) return
        updateSettings(settings.copy(activeCompressPresetId = id))
    }

    fun upsertCompressPreset(preset: CompressPreset) {
        val exists = settings.compressPresets.any { it.id == preset.id }
        val list = if (exists) {
            settings.compressPresets.map { if (it.id == preset.id) it else it }
        } else {
            settings.compressPresets + preset
        }
        updateSettings(
            settings.copy(compressPresets = list, activeCompressPresetId = preset.id),
        )
    }

    fun deleteCompressPreset(id: String) {
        val list = settings.compressPresets.filterNot { it.id == id }
        if (settings.compressPresets.size <= 1 || list.isEmpty()) return
        updateSettings(
            settings.copy(
                compressPresets = list,
                activeCompressPresetId = if (settings.activeCompressPresetId == id) list.first().id
                else settings.activeCompressPresetId,
            ),
        )
    }

    private fun maybeAutoCompress() {
        if (!settings.autoCompress || compressing || isStreaming) return
        if (contextTokens <= settings.compressThreshold) return
        if (activeHistory().size < 6) return
        compress(auto = true)
    }

    private fun compress(auto: Boolean) {
        if (compressing) return
        val all = activeHistory()
        // 保留最近 N 轮（1 轮 = 两条）不压进摘要
        val keep = (settings.compressKeepRounds.coerceIn(0, 10)) * 2
        val history = if (keep > 0 && all.size > keep) all.dropLast(keep) else all
        if (history.size < 2) {
            if (!auto) {
                errorText = if (keep > 0 && all.size <= keep) {
                    "保留轮次太多，没有可压缩的内容"
                } else {
                    "消息太少，先聊几句"
                }
            }
            return
        }
        val profile = settings.modelFor(activeConversation).toConfig()
        if (profile.isFake) {
            if (!auto) errorText = "本地测试模式不压缩，先接上真实模型"
            return
        }

        compressing = true
        val convId = activeConversationId
        val untilId = history.last().id
        val count = history.size
        val personaName = activePersona.name
        val transcript = history.joinToString("\n") { m ->
            val who = if (m.role == "user") settings.userName else personaName
            "$who：${m.text}"
        }

        compressJob = viewModelScope.launch {
            val sb = StringBuilder()
            try {
                remote.stream(
                    profile,
                    settings.activeCompressPreset().prompt,
                    listOf(Message(0, "user", transcript, System.currentTimeMillis())),
                    "off",
                    "none",
                ).collect { chunk -> if (!chunk.reasoning) sb.append(chunk.text) }
                val text = sb.toString().trim()
                if (text.isNotBlank() && convId == activeConversationId) {
                    summaries = summaries + Summary(
                        id = nextSummaryId++,
                        createdAt = System.currentTimeMillis(),
                        untilMessageId = untilId,
                        messageCount = count,
                        text = text,
                        title = "摘要 " + nextSummaryId.minus(1),
                    )
                    repo.saveSummaries(convId, summaries)
                    setActiveSummaryId(-1L)
                }
            } catch (t: Throwable) {
                if (!auto) errorText = "压缩失败：" + (t.message ?: "")
            } finally {
                compressing = false
                refreshTokens()
            }
        }
    }

    // ---------- 上下文 ----------

    private fun activeSummaryList(): List<Summary> {
        if (summaries.isEmpty()) return emptyList()
        val activeId = activeConversation?.activeSummaryId ?: -1L
        val idx = summaries.indexOfFirst { it.id == activeId }
        val end = if (idx >= 0) idx else summaries.lastIndex
        return summaries.take(end + 1)
    }

    private fun cutoffMessageId(): Long = activeSummaryList().lastOrNull()?.untilMessageId ?: 0L

    private fun activeHistory(): List<Message> {
        val cut = cutoffMessageId()
        return messages.filter { it.id > cut && !it.error }
    }

    private fun systemPrompt(): String {
        val base = activePersona.prompt
        val used = activeSummaryList()
        if (used.isEmpty()) return base
        return base + "\n\n【之前对话的摘要】\n" + used.joinToString("\n\n") { it.text }
    }

    private fun refreshTokens() {
        var total = estimateTokens(systemPrompt())
        activeHistory().forEach { total += estimateTokens(it.text) + 4 }
        contextTokens = total
    }

    private fun estimateTokens(text: String): Int {
        var cjk = 0
        var other = 0
        for (ch in text) {
            if (ch.code in 0x4E00..0x9FFF || ch.code in 0x3000..0x303F) cjk++ else other++
        }
        return cjk + other / 3
    }

    // ---------- 设置 / 人设 ----------

    fun updateSettings(new: Settings) {
        settings = new
        remote.sessionId = new.sessionId
        repo.saveSettings(new)
        refreshTokens()
    }

    fun setUserProfile(name: String, avatar: String) {
        updateSettings(settings.copy(userName = name, userAvatar = avatar))
    }

    fun setWallpaper(path: String) {
        updatePersona(activePersona.copy(wallpaper = path))
    }

    fun setWallpaperAlpha(alpha: Float) {
        updatePersona(activePersona.copy(wallpaperAlpha = alpha.coerceIn(0f, 1f)))
    }

    // ---------- 供应商 / 模型 ----------

    fun setActivePreset(modelId: String) {
        if (settings.modelById(modelId) == null) return
        updateSettings(settings.copy(activePresetId = modelId))
    }

    fun addProvider(name: String, baseUrl: String, apiKey: String, models: List<PresetModel>): Provider {
        val provider = Provider(
            id = newProviderId(),
            name = name,
            baseUrl = baseUrl,
            apiKey = apiKey,
            models = models,
        )
        updateSettings(
            settings.copy(
                providers = settings.providers + provider,
                activePresetId = models.firstOrNull()?.id ?: settings.activePresetId,
            ),
        )
        return provider
    }

    fun updateProvider(provider: Provider) {
        updateSettings(
            settings.copy(providers = settings.providers.map { if (it.id == provider.id) provider else it }),
        )
    }

    fun deleteProvider(id: String) {
        val remaining = settings.providers.filterNot { it.id == id }
        if (remaining.isEmpty()) return
        val removedModelIds = settings.providers.firstOrNull { it.id == id }?.models?.map { it.id }.orEmpty()
        conversations = conversations.map {
            if (it.presetId in removedModelIds) it.copy(presetId = "") else it
        }
        repo.saveConversations(conversations)
        val active = if (settings.activePresetId in removedModelIds) {
            remaining.first().models.firstOrNull()?.id ?: ""
        } else {
            settings.activePresetId
        }
        updateSettings(settings.copy(providers = remaining, activePresetId = active))
    }

    /** 往供应商里加模型（批量） */
    fun addModels(providerId: String, modelIds: List<String>) {
        val provider = settings.providers.firstOrNull { it.id == providerId } ?: return
        val existing = provider.models.map { it.modelId }.toSet()
        val fresh = modelIds.filter { it.isNotBlank() && it !in existing }
            .map { PresetModel(id = newModelId(), modelId = it) }
        if (fresh.isEmpty()) return
        val updated = provider.copy(models = provider.models + fresh)
        updateSettings(
            settings.copy(
                providers = settings.providers.map { if (it.id == providerId) updated else it },
                activePresetId = if (settings.activePresetId.isBlank()) fresh.first().id else settings.activePresetId,
            ),
        )
    }

    fun updateModel(providerId: String, model: PresetModel) {
        val provider = settings.providers.firstOrNull { it.id == providerId } ?: return
        val updated = provider.copy(models = provider.models.map { if (it.id == model.id) model else it })
        updateSettings(
            settings.copy(providers = settings.providers.map { if (it.id == providerId) updated else it }),
        )
    }

    fun deleteModel(providerId: String, modelId: String) {
        val provider = settings.providers.firstOrNull { it.id == providerId } ?: return
        val updated = provider.copy(models = provider.models.filterNot { it.id == modelId })
        if (updated.models.isEmpty()) {
            deleteProvider(providerId)
            return
        }
        conversations = conversations.map {
            if (it.presetId == modelId) it.copy(presetId = "") else it
        }
        repo.saveConversations(conversations)
        updateSettings(
            settings.copy(
                providers = settings.providers.map { if (it.id == providerId) updated else it },
                activePresetId = if (settings.activePresetId == modelId) updated.models.first().id
                else settings.activePresetId,
            ),
        )
    }

    /** 指定某个会话用哪个模型；空字符串 = 跟随全局 */
    fun setConversationPreset(conversationId: String, presetId: String) {
        conversations = conversations.map {
            if (it.id == conversationId) it.copy(presetId = presetId) else it
        }
        repo.saveConversations(conversations)
    }

    /** 指定某个会话的思考档位 */
    fun setConversationThinking(conversationId: String, level: String) {
        conversations = conversations.map {
            if (it.id == conversationId) it.copy(thinking = level) else it
        }
        repo.saveConversations(conversations)
    }

    fun setThemeMode(mode: String) {
        updateSettings(settings.copy(themeMode = mode))
    }

    fun setFontStep(step: Int) {
        updateSettings(settings.copy(fontStep = step.coerceIn(0, 4)))
    }

    fun setInputAlpha(alpha: Float) {
        updateSettings(settings.copy(inputAlpha = alpha.coerceIn(0f, 1f)))
    }

    fun setBubbleAlpha(alpha: Float) {
        updateSettings(settings.copy(bubbleAlpha = alpha.coerceIn(0f, 1f)))
    }

    fun setReasoningAlpha(alpha: Float) {
        updateSettings(settings.copy(reasoningAlpha = alpha.coerceIn(0f, 1f)))
    }

    fun activePresetName(): String = settings.modelFor(activeConversation).label()

    /** 检测某个地址 + key 下有哪些模型可用 */
    suspend fun detectModels(baseUrl: String, apiKey: String): List<String> =
        remote.listModels(
            ProviderConfig(
                presetId = "custom",
                name = "",
                baseUrl = baseUrl,
                model = "",
                apiKey = apiKey,
            ),
        )

    fun setActivePersona(id: String) {
        if (settings.personas.none { it.id == id }) return
        updateSettings(settings.copy(activePersonaId = id))
        refreshTokens()
    }

    fun addPersona(name: String): Persona {
        val persona = Persona(id = "p-" + UUID.randomUUID().toString().take(6), name = name)
        updateSettings(settings.copy(personas = settings.personas + persona, activePersonaId = persona.id))
        return persona
    }

    fun updatePersona(persona: Persona) {
        updateSettings(
            settings.copy(personas = settings.personas.map { if (it.id == persona.id) persona else it }),
        )
        refreshTokens()
    }

    fun deletePersona(id: String) {
        if (settings.personas.size <= 1) return
        val list = settings.personas.filterNot { it.id == id }
        conversations.filter { it.personaId == id }.forEach { repo.deleteConversation(it.id) }
        conversations = conversations.filterNot { it.personaId == id }
        repo.saveConversations(conversations)
        updateSettings(
            settings.copy(
                personas = list,
                activePersonaId = if (settings.activePersonaId == id) list.first().id else settings.activePersonaId,
            ),
        )
        if (activeConversation == null) {
            conversations.firstOrNull()?.let { openConversation(it.id) }
        }
    }

    fun restoreDefaultPersona(id: String) {
        val current = settings.personas.firstOrNull { it.id == id } ?: return
        updatePersona(current.copy(prompt = DEFAULT_PERSONA.prompt))
    }

    fun importImage(uri: android.net.Uri): String? = repo.importImage(uri)
}
