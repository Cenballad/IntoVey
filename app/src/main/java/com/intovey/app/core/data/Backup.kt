package com.intovey.app.core.data

import android.content.Context
import android.net.Uri
import com.intovey.app.core.model.Conversation
import com.intovey.app.core.model.Message
import com.intovey.app.core.model.Persona
import com.intovey.app.core.model.Settings
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * IntoVey 自己的备份：把 filesDir/whisper 整个目录打成一个 zip。
 * 里面包含 settings.json（含 API key）、conversations.json、conv 目录、images 目录。
 */
object Backup {

    const val FORMAT = "intovey-backup"
    const val VERSION = 1

    /** 打包，返回写入的文件数 */
    fun export(context: Context, root: File, uri: Uri): Int {
        var count = 0
        context.contentResolver.openOutputStream(uri)?.use { os ->
            ZipOutputStream(os.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(
                    """{"format":"$FORMAT","version":$VERSION,"createdAt":${System.currentTimeMillis()}}"""
                        .toByteArray(),
                )
                zip.closeEntry()

                root.walkTopDown().filter { it.isFile }.sortedBy { it.path }.forEach { file ->
                    val rel = file.relativeTo(root).invariantSeparatorsPath
                    if (rel == "manifest.json") return@forEach
                    zip.putNextEntry(ZipEntry(rel))
                    file.inputStream().buffered().use { it.copyTo(zip) }
                    zip.closeEntry()
                    count++
                }
            }
        }
        return count
    }

    /** 还原：先解到临时目录并校验 manifest，再把旧目录换掉 */
    fun restore(context: Context, root: File, uri: Uri): Boolean {
        val parent = root.parentFile ?: return false
        val tmp = File(parent, "whisper-restore")
        tmp.deleteRecursively()
        if (!tmp.mkdirs()) return false

        context.contentResolver.openInputStream(uri)?.use { unzip(it, tmp) } ?: return false

        val manifest = File(tmp, "manifest.json")
        val valid = manifest.exists() && manifest.readText().contains(FORMAT)
        if (!valid) {
            tmp.deleteRecursively()
            return false
        }

        val old = File(parent, "whisper-old")
        old.deleteRecursively()
        if (root.exists()) root.renameTo(old)
        val moved = tmp.renameTo(root)
        if (!moved) {
            // 回滚
            if (!root.exists() && old.exists()) old.renameTo(root)
            tmp.deleteRecursively()
            return false
        }
        old.deleteRecursively()
        return true
    }

    /** 解出备份内容但不落盘，用于「合并导入」 */
    fun readBundle(context: Context, uri: Uri): Bundle? {
        val tmp = File(context.cacheDir, "intovey-restore")
        tmp.deleteRecursively()
        tmp.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { unzip(it, tmp) } ?: return null
        if (!File(tmp, "manifest.json").exists()) {
            tmp.deleteRecursively()
            return null
        }
        val json = Json { ignoreUnknownKeys = true }
        val settings = runCatching {
            json.decodeFromString<Settings>(File(tmp, "settings.json").readText())
        }.getOrNull() ?: return null
        val conversations = runCatching {
            json.decodeFromString<List<Conversation>>(File(tmp, "conversations.json").readText())
        }.getOrDefault(emptyList())
        val messages = conversations.associate { c ->
            val f = File(tmp, "conv/${c.id}-messages.json")
            c.id to if (f.exists()) {
                runCatching { json.decodeFromString<List<Message>>(f.readText()) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        }
        return Bundle(settings.personas, conversations, messages, File(tmp, "images"))
    }

    data class Bundle(
        val personas: List<Persona>,
        val conversations: List<Conversation>,
        val messages: Map<String, List<Message>>,
        val imagesDir: File,
    )

    private fun unzip(input: InputStream, dest: File) {
        val bytes = input.readBytes()
        ZipReader.entries(bytes).forEach { entry ->
            val safe = entry.name.replace('\\', '/')
            if (!safe.endsWith("/") && !safe.startsWith("/") && !safe.contains("..")) {
                val out = File(dest, safe)
                out.parentFile?.mkdirs()
                out.writeBytes(ZipReader.read(bytes, entry))
            }
        }
    }
}
