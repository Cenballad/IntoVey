package com.intovey.app.core.data

import android.content.Context
import android.net.Uri
import com.intovey.app.core.model.Conversation
import com.intovey.app.core.model.Message
import com.intovey.app.core.model.Settings
import com.intovey.app.core.model.Summary
import com.intovey.app.core.model.migrated
import kotlinx.serialization.serializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class Repo(private val context: Context) {

    private val root = File(context.filesDir, "whisper").apply { mkdirs() }
    private val convDir = File(root, "conv").apply { mkdirs() }
    private val imageDir = File(root, "images").apply { mkdirs() }

    private val settingsFile = File(root, "settings.json")
    private val conversationsFile = File(root, "conversations.json")

    private inline fun <reified T> read(file: File, fallback: () -> T): T {
        if (!file.exists()) return fallback()
        return runCatching { json.decodeFromString(serializer<T>(), file.readText()) }
            .getOrDefault(fallback())
    }

    private inline fun <reified T> write(file: File, value: T) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(json.encodeToString(serializer<T>(), value))
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }
    }

    // ---------- 设置 ----------

    fun loadSettings(): Settings {
        var s = read(settingsFile) { Settings() }.migrated()
        if (s.sessionId.isBlank()) s = s.copy(sessionId = UUID.randomUUID().toString())
        write(settingsFile, s)
        return s
    }

    fun saveSettings(s: Settings) = write(settingsFile, s)

    // ---------- 会话 ----------

    fun loadConversations(): List<Conversation> =
        read<List<Conversation>>(conversationsFile) { emptyList() }.sortedByDescending { it.updatedAt }

    fun saveConversations(list: List<Conversation>) = write(conversationsFile, list)

    fun deleteConversation(id: String) {
        File(convDir, "$id-messages.json").delete()
        File(convDir, "$id-summaries.json").delete()
    }

    // ---------- 消息 ----------

    fun loadMessages(convId: String): List<Message> =
        read<List<Message>>(File(convDir, "$convId-messages.json")) { emptyList() }

    fun saveMessages(convId: String, list: List<Message>) =
        write(File(convDir, "$convId-messages.json"), list)

    // ---------- 摘要 ----------

    fun loadSummaries(convId: String): List<Summary> =
        read<List<Summary>>(File(convDir, "$convId-summaries.json")) { emptyList() }

    fun saveSummaries(convId: String, list: List<Summary>) =
        write(File(convDir, "$convId-summaries.json"), list)

    // ---------- 图片 ----------

    /** 把选中的图片复制进应用私有目录，返回绝对路径。 */
    fun importImage(uri: Uri): String? = runCatching {
        val dest = File(imageDir, "img-" + UUID.randomUUID().toString().take(8) + ".jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        dest.absolutePath
    }.getOrNull()

    /** 从已有文件复制一张图片进来（Kelivo 导入用） */
    fun importImageFile(source: File): String? = runCatching {
        val ext = source.extension.ifBlank { "jpg" }
        val dest = File(imageDir, "img-" + UUID.randomUUID().toString().take(8) + "." + ext)
        source.inputStream().use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        dest.absolutePath
    }.getOrNull()

    /** 数据根目录（备份导出用） */
    fun rootDir(): File = root

    fun newId(): String = "c-" + UUID.randomUUID().toString().take(8)

    private companion object {
        val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    }
}
