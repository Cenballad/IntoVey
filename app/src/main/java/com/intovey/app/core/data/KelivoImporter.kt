package com.intovey.app.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.intovey.app.core.model.Conversation
import com.intovey.app.core.model.DEFAULT_PROMPT
import com.intovey.app.core.model.Message
import com.intovey.app.core.model.Persona
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 从 Kelivo 的备份包（kelivo-backup-*.zip）导入角色 / 对话 / 消息。
 *
 * 包结构：manifest.json、settings.json、database/kelivo.db（SQLite）、avatars 与 images 目录。
 * 注意这个 zip 的 EOCD 写坏了（磁盘字段是 0xFFFF），所以必须用流式的 ZipInputStream，
 * 不能用需要中央目录的 ZipFile。
 */
object KelivoImporter {

    data class Data(
        val personas: List<Persona>,
        val conversations: List<Conversation>,
        val messages: Map<String, List<Message>>,
        val mediaFiles: Int,
        val avatarsApplied: Int,
        val backgroundsApplied: Int,
    ) {
        val messageCount: Int get() = messages.values.sumOf { it.size }
    }

    private const val DB_ENTRY = "database/kelivo.db"

    fun read(context: Context, uri: Uri, repo: Repo): Data {
        val cache = File(context.cacheDir, "kelivo-import")
        cache.deleteRecursively()
        cache.mkdirs()
        val dbFile = File(cache, "kelivo.db")
        val media = HashMap<String, File>()

        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("打不开备份包")
        ZipReader.entries(bytes).forEach { entry ->
            val name = entry.name.replace('\\', '/')
            when {
                name == DB_ENTRY -> dbFile.writeBytes(ZipReader.read(bytes, entry))
                name.startsWith("avatars/") || name.startsWith("images/") -> {
                    val base = name.substringAfterLast('/')
                    if (base.isNotBlank()) {
                        val data = ZipReader.read(bytes, entry)
                        if (data.isNotEmpty()) {
                            val f = File(cache, base)
                            f.writeBytes(data)
                            media[base] = f
                        }
                    }
                }
            }
        }

        if (!dbFile.exists() || dbFile.length() == 0L) error("备份包里没有 database/kelivo.db")

        val personas = ArrayList<Persona>()
        val conversations = ArrayList<Conversation>()
        val messages = LinkedHashMap<String, List<Message>>()
        var avatarsApplied = 0
        var backgroundsApplied = 0

        val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val personaById = HashMap<String, Persona>()

            db.rawQuery("SELECT id, payload FROM assistant_rows ORDER BY sort_order", null).use { c ->
                while (c.moveToNext()) {
                    val payload = runCatching { JSONObject(c.getString(1)) }.getOrNull() ?: continue
                    val name = payload.optString("name").ifBlank { "未命名角色" }
                    val prompt = payload.optString("systemPrompt").ifBlank { DEFAULT_PROMPT }
                    val avatar = importMedia(repo, media, payload.optString("avatar"))
                    val background = importMedia(repo, media, payload.optString("background"))
                    if (avatar.isNotBlank()) avatarsApplied++
                    if (background.isNotBlank()) backgroundsApplied++
                    val persona = Persona(
                        id = "p-" + java.util.UUID.randomUUID().toString().take(8),
                        name = name,
                        avatar = avatar,
                        prompt = prompt,
                        wallpaper = background,
                        wallpaperAlpha = 0.35f,
                    )
                    personas += persona
                    personaById[c.getString(0)] = persona
                }
            }

            db.rawQuery(
                "SELECT id, title, assistant_id, created_at, updated_at FROM conversation_rows ORDER BY created_at",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val kelivoId = c.getString(0)
                    val persona = personaById[c.getString(2)]
                    if (persona == null) {
                        // 会话挂在一个不存在的角色上：建个占位角色，别丢内容
                        val orphan = Persona(
                            id = "p-" + java.util.UUID.randomUUID().toString().take(8),
                            name = "未命名角色",
                        )
                        personas += orphan
                        personaById[c.getString(2)] = orphan
                    }
                    val owner = personaById[c.getString(2)] ?: continue
                    val createdMs = c.getLong(3) / 1000L
                    val updatedRaw = c.getLong(4).takeIf { it > 0 } ?: c.getLong(3)
                    val conv = Conversation(
                        id = repo.newId(),
                        personaId = owner.id,
                        title = c.getString(1).ifBlank { "新的对话" },
                        createdAt = createdMs,
                        updatedAt = updatedRaw / 1000L,
                    )
                    conversations += conv
                    messages[conv.id] = readMessages(db, kelivoId)
                }
            }
        } finally {
            db.close()
        }

        cache.deleteRecursively()
        return Data(personas, conversations, messages, media.size, avatarsApplied, backgroundsApplied)
    }

    private fun readMessages(db: SQLiteDatabase, conversationId: String): List<Message> {
        val out = ArrayList<Message>()
        var id = 1L
        db.rawQuery(
            """
            SELECT m.role, m.timestamp, p.payload
            FROM message_rows m
            JOIN message_part_rows p ON p.revision_id = m.id
            WHERE m.conversation_id = ? AND p.kind = 'text'
            ORDER BY m.message_order, p.ordinal
            """.trimIndent(),
            arrayOf(conversationId),
        ).use { c ->
            while (c.moveToNext()) {
                val role = c.getString(0)
                if (role != "user" && role != "assistant") continue
                val text = c.getString(2).orEmpty()
                if (text.isBlank()) continue
                out += Message(
                    id = id++,
                    role = role,
                    text = text,
                    ts = c.getLong(1) / 1000L,
                )
            }
        }
        return out
    }

    /** Kelivo 存的是绝对路径，取文件名到备份里找同名文件，再复制进我们的目录 */
    private fun importMedia(repo: Repo, media: Map<String, File>, path: String): String {
        if (path.isBlank()) return ""
        val base = path.substringAfterLast('/')
        var file = media[base]
        if (file == null) {
            // 名字对不上时退一步：按 uuid 找（时间戳后缀可能不同）
            val key = UUID_PATTERN.find(base)?.value
            if (key != null) {
                file = media.entries.firstOrNull { it.key.contains(key) }?.value
            }
        }
        if (file == null) return ""
        return repo.importImageFile(file).orEmpty()
    }

    private val UUID_PATTERN =
        Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
}
