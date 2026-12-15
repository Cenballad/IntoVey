package com.intovey.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Message(
    val id: Long,
    val role: String,
    val text: String,
    val ts: Long,
    val error: Boolean = false,
    /** 模型返回的思考过程（reasoning_content） */
    val reasoning: String = "",
    /** 思考花了多久（毫秒），0 = 没记录 */
    val reasoningMs: Long = 0,
)

@Serializable
data class Conversation(
    val id: String,
    val personaId: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    /** 指定用哪个模型条目（PresetModel.id）；空 = 跟随全局默认 */
    val presetId: String = "",
    /** 思考档位：off / auto / low / medium / high */
    val thinking: String = "auto",
    /** 正在使用的摘要 id；-1 = 用最新一条 */
    val activeSummaryId: Long = -1L,
)

@Serializable
data class Persona(
    val id: String,
    val name: String,
    val avatar: String = "",
    val prompt: String = DEFAULT_PROMPT,
    val builtin: Boolean = false,
    /** 这个角色自己的聊天背景；空 = 纯色 */
    val wallpaper: String = "",
    val wallpaperAlpha: Float = 0.35f,
)

/** 供应商下的一个模型 */
@Serializable
data class PresetModel(
    val id: String,
    /** 接口里用的模型 ID，例如 deepseek-v4.1-flash */
    val modelId: String,
    /** 显示名称；空 = 跟随 modelId */
    val displayName: String = "",
    /** 思考参数格式：auto / effort / thinking_type / enable_thinking / none */
    val thinkingFormat: String = "auto",
) {
    fun label(): String = displayName.ifBlank { modelId.ifBlank { "未命名模型" } }
}

/** 一个供应商：地址 + key + 若干模型 */
@Serializable
data class Provider(
    val id: String,
    /** 供应商名，例如 OpenCode Go */
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val models: List<PresetModel> = emptyList(),
) {
    val isFake: Boolean get() = baseUrl.isBlank()

    fun label(): String = if (isFake) "本地测试" else name.ifBlank { "未命名供应商" }
}

/** 当前生效的「供应商 + 模型」 */
data class ActiveModel(val provider: Provider, val model: PresetModel) {
    fun label(): String = if (provider.isFake) "本地测试" else model.label()

    fun toConfig(): ProviderConfig = ProviderConfig(
        presetId = if (provider.isFake) "fake" else "custom",
        name = provider.name,
        baseUrl = provider.baseUrl,
        model = model.modelId,
        apiKey = provider.apiKey,
    )
}

@Serializable
data class ProviderConfig(
    val presetId: String = "fake",
    val name: String = "本地测试",
    val baseUrl: String = "",
    val model: String = "",
    val apiKey: String = "",
) {
    val isFake: Boolean get() = presetId == "fake" || baseUrl.isBlank()
    fun shortName(): String = if (isFake) "本地测试" else name.ifBlank { model }
}

@Serializable
data class Summary(
    val id: Long,
    val createdAt: Long,
    val untilMessageId: Long,
    val messageCount: Int,
    val text: String,
    val title: String = "",
) {
    fun label(): String = title.ifBlank { "摘要 $id" }
}

/** 记忆压缩预设 */
@Serializable
data class CompressPreset(
    val id: String,
    val name: String,
    val prompt: String,
    val builtin: Boolean = false,
)

/** 旧版单向模型结构，只用于迁移 */
@Serializable
data class LegacyPreset(
    val id: String,
    val name: String = "",
    val presetId: String = "fake",
    val baseUrl: String = "",
    val model: String = "",
    val apiKey: String = "",
    val displayName: String = "",
    val thinkingFormat: String = "auto",
)

@Serializable
data class Settings(
    val providers: List<Provider> = emptyList(),
    /** 默认模型条目的 id */
    val activePresetId: String = "",
    val personas: List<Persona> = emptyList(),
    val activePersonaId: String = "",
    val userName: String = "我",
    val userAvatar: String = "",
    val wallpaper: String = "",
    val wallpaperAlpha: Float = 0.35f,
    val sessionId: String = "",
    val autoCompress: Boolean = true,
    val compressThreshold: Int = 100_000,
    /** 压缩时保留最近几轮（1 轮 = 一来一回两条消息） */
    val compressKeepRounds: Int = 1,
    val compressPresets: List<CompressPreset> = emptyList(),
    val activeCompressPresetId: String = "",
    /** 外观：system / light / dark */
    val themeMode: String = "system",
    /** 字号档位 0..4，默认 1（= 现有字号） */
    val fontStep: Int = 1,
    /** 毛玻璃底色不透明度 0..1：输入框 / 消息气泡 / 深度思考卡片 */
    val inputAlpha: Float = 0.78f,
    val bubbleAlpha: Float = 0.72f,
    val reasoningAlpha: Float = 0.55f,
    /** 旧字段，仅用于迁移 */
    @SerialName("presets") val legacyPresets: List<LegacyPreset> = emptyList(),
    @SerialName("provider") val legacyProvider: ProviderConfig = ProviderConfig(),
    @SerialName("compressPrompt") val legacyCompressPrompt: String = "",
) {
    fun persona(id: String): Persona? = personas.firstOrNull { it.id == id }

    fun activePersona(): Persona =
        persona(activePersonaId) ?: personas.firstOrNull() ?: DEFAULT_PERSONA

    fun allModels(): List<ActiveModel> =
        providers.flatMap { p -> p.models.map { m -> ActiveModel(p, m) } }

    fun modelById(id: String): ActiveModel? =
        allModels().firstOrNull { it.model.id == id }

    fun activeModel(): ActiveModel =
        modelById(activePresetId) ?: allModels().firstOrNull() ?: DEFAULT_ACTIVE

    fun modelFor(conversation: Conversation?): ActiveModel {
        val id = conversation?.presetId.orEmpty()
        if (id.isNotBlank()) modelById(id)?.let { return it }
        return activeModel()
    }

    fun activeCompressPreset(): CompressPreset =
        compressPresets.firstOrNull { it.id == activeCompressPresetId }
            ?: compressPresets.firstOrNull()
            ?: DEFAULT_COMPRESS_PRESET
}

val DEFAULT_PERSONA = Persona(
    id = "default",
    name = "助手",
    prompt = "你是一个温和、直接的聊天对象。回复简短自然，不用敬语套话，不主动说自己是 AI。",
    builtin = true,
)

val DEFAULT_PROVIDER = Provider(
    id = "prov-default",
    name = "本地测试",
    baseUrl = "",
    apiKey = "",
    models = listOf(PresetModel(id = "m-default", modelId = "local")),
)

val DEFAULT_ACTIVE = ActiveModel(DEFAULT_PROVIDER, DEFAULT_PROVIDER.models.first())

val DEFAULT_PROMPT = """
你是一个温和、直接的聊天对象。回复简短自然，不用敬语套话，不主动说自己是 AI，也不要使用"希望能帮到你"这类客服腔。
""".trimIndent()

/** 内置压缩预设：角色扮演 */
val ROLEPLAY_COMPRESS_PROMPT = """
生成用于继续当前角色扮演的连续性摘要。不要扮演角色，不写下一段剧情，不替玩家决定行动。

重点保留：
1. 当前有效的作者要求、角色分工、叙事视角，以及玩家保留控制权的角色和行为。
2. 当前时间、地点、在场人物、事件停在什么时刻；只有原文有依据才填写。
3. 影响后续的重要事件，按先后保留行为、动机、反应和后果，指明谁做了什么。
4. 当前人物状态：伤势、能力限制、情绪、信任与关系变化；情绪和动机仅保留叙述明确支持的内容。
5. 物品归属、承诺、债务、任务、秘密和未解决冲突，保留当前状态与必要变化原因。
6. 角色知识分别归属：已知、相信、怀疑、误解、隐瞒、明确不知道或原文未交代。不能把未交代知情当成明确不知情，也不可把一个角色的发现传播成共同知识。
7. 区分聊天中已确立的世界事实、作者的明确修订与角色认知。仅供理解的世界书参考不能自行升级为持久 canon 或角色知识。
8. 已出现的伏笔、尚未兑现的承诺、开放的剧情线；不发明后续发展。
9. 作者明确的 OOC 设定修订、改名、回滚和 retcon。忽略无关 OOC 闲聊，但保留会改变有效设定的修订，并标记被替代版本。
10. 对含混或冲突内容保留归属与不确定性，不替作者裁定未确定的 canon。
11. 保留明确约定的输出语言、人称、时态、对白与叙述方式、回复形式，以及有原文依据的角色说话特点。必要时保留极少量真实原句作为风格锚点；不要创造夸张口癖，也不要把一次情绪表达当成永久风格。

建议结构：作者约束；当前场景；关键事件；人物与物品状态；各角色知识；未解决线索；有效修订。
可省略没有内容的栏目。重要称呼、特殊术语和少量必须精确保留的原句维持原样。
不要把旧争执长期写成角色当前情绪；关系已经变化时保留现在的状态。
""".trimIndent()

val ROLEPLAY_COMPRESS_PRESET = CompressPreset(
    id = "roleplay",
    name = "角色扮演",
    prompt = ROLEPLAY_COMPRESS_PROMPT,
    builtin = true,
)

val DEFAULT_COMPRESS_PRESET = ROLEPLAY_COMPRESS_PRESET

/** 灵感回复用的提示词：让模型猜用户接下来会说什么 */
val INSPIRATION_PROMPT = """
你就是聊天记录里的「用户」本人。下面是你和对方的聊天，请写出你自己接下来可能发的 3 条消息。

铁律（违反任何一条就算失败）：
1. 三条都必须是你（用户）要说的话，第一人称，就像你自己在手机上打字。
2. 绝对不要替对方说话、不要描写对方的动作或心理，不要写对方的反应。
3. 括号里只能是你自己的动作，例如「（把书合上）」「（笑了一下）」；出现对方的动作就是错的。
4. 可以接话、反问、调侃、推进关系，但要像你随口说出来的，不要客服腔。
5. 每条 15 到 45 个字。只输出三行文本，每行一条；不要编号、不要引号、不要解释。

反例（错，这是在替对方演）：
（她低下头，脸红着小声说）你怎么这么直接啊。

正例（对，这是用户的话）：
（把书往她那边推了推）那你呢，你怎么想的？
""".trimIndent()

val THRESHOLD_MIN = 10_000
val THRESHOLD_MAX = 1_000_000

/** 阈值显示：小于 1M 一律用 K，正好 1M 才显示 M */
fun formatThreshold(tokens: Int): String =
    if (tokens >= THRESHOLD_MAX) "1M" else "${tokens / 1000}K"

/** 解析用户输入：默认单位 K，输入带 M/m 后缀则按 M */
fun parseThreshold(raw: String): Int? {
    val t = raw.trim().lowercase()
    if (t.isEmpty()) return null
    return if (t.endsWith("m")) {
        t.dropLast(1).trim().toDoubleOrNull()?.let { (it * 1_000_000).toInt() }
    } else {
        val s = t.removeSuffix("k").trim()
        s.toDoubleOrNull()?.let { (it * 1000).toInt() }
    }?.coerceIn(THRESHOLD_MIN, THRESHOLD_MAX)
}

/** 新建供应商时给的常见供应商模板 */
data class ProviderPreset(val label: String, val baseUrl: String, val hint: String)

val PROVIDER_PRESETS = listOf(
    ProviderPreset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
    ProviderPreset("Kimi", "https://api.moonshot.cn/v1", "kimi-latest"),
    ProviderPreset("通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
    ProviderPreset("智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
    ProviderPreset("硅基流动", "https://api.siliconflow.cn/v1", "deepseek-ai/DeepSeek-V3"),
    ProviderPreset("火山方舟", "https://ark.cn-beijing.volces.com/api/v3", "doubao-pro-32k"),
    ProviderPreset("OpenCode Go", "https://opencode.ai/inference/go/openai/v1", "deepseek-v4.1-flash"),
    ProviderPreset("OpenCode", "https://opencode.ai/inference/openai/v1", "deepseek-v4.1-flash"),
    ProviderPreset("OpenRouter", "https://openrouter.ai/api/v1", "deepseek/deepseek-chat"),
    ProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    ProviderPreset("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash"),
    ProviderPreset("xAI", "https://api.x.ai/v1", "grok-4"),
    ProviderPreset("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    ProviderPreset("Together", "https://api.together.ai/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
    ProviderPreset("MiniMax", "https://api.minimax.chat/v1", "abab6.5s-chat"),
    ProviderPreset("阶跃星辰", "https://api.stepfun.com/v1", "step-2-16k"),
    ProviderPreset("零一万物", "https://api.lingyiwanwu.com/v1", "yi-lightning"),
    ProviderPreset("Mistral", "https://api.mistral.ai/v1", "mistral-large-latest"),
)

/** 思考档位：显示名与副标题 */
val THINKING_LEVELS = listOf(
    Triple("off", "关闭", "关闭推理，直接回答"),
    Triple("auto", "自动", "交给模型自己决定"),
    Triple("low", "低", "少量思考，回得快一点"),
    Triple("medium", "中", "多花一点时间想清楚"),
    Triple("high", "高", "尽量深思，慢一些"),
)

fun thinkingLabel(level: String): String =
    THINKING_LEVELS.firstOrNull { it.first == level }?.second ?: "自动"

fun thinkingHint(level: String): String =
    THINKING_LEVELS.firstOrNull { it.first == level }?.third ?: "交给模型自己决定"

val THINKING_FORMATS = listOf(
    "auto" to "自动推断",
    "effort" to "reasoning_effort",
    "thinking_type" to "thinking.type",
    "enable_thinking" to "enable_thinking",
    "none" to "不支持",
)

/** 字号：5 档，第 2 档 = 现有 15sp，每档 ±1sp */
val FONT_STEPS = listOf(14f, 15f, 16f, 17f, 18f)

fun fontSp(step: Int): Float = FONT_STEPS[step.coerceIn(0, FONT_STEPS.lastIndex)]

fun fontLabel(step: Int): String = when (step.coerceIn(0, FONT_STEPS.lastIndex)) {
    0 -> "小"
    1 -> "标准"
    2 -> "大"
    3 -> "更大"
    else -> "超大"
}

fun newProviderId(): String = "pv-" + UUID.randomUUID().toString().take(6)

fun newModelId(): String = "m-" + UUID.randomUUID().toString().take(8)

fun newCompressPresetId(): String = "cp-" + UUID.randomUUID().toString().take(6)

/** 把旧结构迁移到「供应商 → 多模型」与压缩预设。幂等。 */
fun Settings.migrated(): Settings {
    var s = this

    if (s.providers.isEmpty()) {
        val legacy = s.legacyPresets.filter { it.presetId != "fake" || it.baseUrl.isNotBlank() }
        val providers = mutableListOf<Provider>()
        if (legacy.isNotEmpty()) {
            legacy.groupBy { it.baseUrl.trim() to it.apiKey.trim() }.forEach { (key, items) ->
                providers += Provider(
                    id = "pv-" + key.first.hashCode().toString().takeLast(6),
                    name = items.first().name.ifBlank { "供应商" },
                    baseUrl = key.first,
                    apiKey = key.second,
                    models = items.map { p ->
                        // 保留原 id，会话里的 presetId 才不会失效
                        PresetModel(
                            id = p.id,
                            modelId = p.model,
                            displayName = p.displayName,
                            thinkingFormat = p.thinkingFormat,
                        )
                    },
                )
            }
        }
        if (providers.isEmpty()) providers += DEFAULT_PROVIDER
        s = s.copy(providers = providers)
    }

    if (s.modelById(s.activePresetId) == null) {
        s = s.copy(activePresetId = s.allModels().first().model.id)
    }

    if (s.compressPresets.isEmpty()) {
        s = s.copy(
            compressPresets = listOf(ROLEPLAY_COMPRESS_PRESET),
            activeCompressPresetId = ROLEPLAY_COMPRESS_PRESET.id,
        )
    }
    // 早期版本自动迁出过一条「原来的提示词」，按要求去掉
    if (s.compressPresets.any { it.id == "legacy" }) {
        val list = s.compressPresets.filterNot { it.id == "legacy" }
        s = s.copy(
            compressPresets = list,
            activeCompressPresetId = if (s.activeCompressPresetId == "legacy") list.first().id
            else s.activeCompressPresetId,
        )
    }
    if (s.compressPresets.none { it.id == s.activeCompressPresetId }) {
        s = s.copy(activeCompressPresetId = s.compressPresets.first().id)
    }

    // 老的默认阈值 64K → 新默认 100K
    if (s.compressThreshold == 64_000) s = s.copy(compressThreshold = 100_000)

    if (s.personas.isEmpty()) {
        s = s.copy(personas = listOf(DEFAULT_PERSONA), activePersonaId = DEFAULT_PERSONA.id)
    }
    if (s.personas.none { it.id == s.activePersonaId }) {
        s = s.copy(activePersonaId = s.personas.first().id)
    }

    // 旧版壁纸是全局的：一次性分给当时已有的角色，之后各管各的
    if (s.wallpaper.isNotBlank()) {
        val legacyWallpaper = s.wallpaper
        val legacyAlpha = s.wallpaperAlpha
        s = s.copy(
            personas = s.personas.map {
                if (it.wallpaper.isBlank()) it.copy(wallpaper = legacyWallpaper, wallpaperAlpha = legacyAlpha) else it
            },
            wallpaper = "",
        )
    }
    return s
}
