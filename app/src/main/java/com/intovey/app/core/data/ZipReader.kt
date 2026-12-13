package com.intovey.app.core.data

import java.util.zip.Inflater

/**
 * 自己解析 zip，不用 ZipInputStream。
 *
 * 原因：Kelivo 的备份包把图片按 method=0（stored）写，长度只记在中央目录里，
 * 本地文件头是 0 + data descriptor。ZipInputStream 无法判断这种条目在哪结束，
 * 会直接读不出内容（数据库是 deflate，所以只有图片丢）。
 * 这里从中央目录拿真实长度和偏移，逐个取数据。
 */
object ZipReader {

    class Entry(
        val name: String,
        val method: Int,
        val compressedSize: Long,
        val size: Long,
        val localHeaderOffset: Long,
    )

    fun entries(bytes: ByteArray): List<Entry> {
        val eocd = findEocd(bytes) ?: error("不是 zip 文件")
        var cdOffset = u32(bytes, eocd + 16).toLong()
        var total = u16(bytes, eocd + 10)

        // zip64 扩展
        val locator = eocd - 20
        if (locator >= 0 && u32(bytes, locator) == 0x07064b50L) {
            val z64 = u64(bytes, locator + 8)
            if (z64 > 0 && z64 < bytes.size && u32(bytes, z64.toInt()) == 0x06064b50L) {
                val base = z64.toInt()
                total = u64(bytes, base + 32).toInt()
                cdOffset = u64(bytes, base + 48)
            }
        }

        val out = ArrayList<Entry>(total)
        var p = cdOffset.toInt()
        for (i in 0 until total) {
            if (p + 46 > bytes.size || u32(bytes, p) != 0x02014b50L) break
            val method = u16(bytes, p + 10)
            var csize = u32(bytes, p + 20)
            var usize = u32(bytes, p + 24)
            val nameLen = u16(bytes, p + 28)
            val extraLen = u16(bytes, p + 30)
            val commentLen = u16(bytes, p + 32)
            var localOffset = u32(bytes, p + 42)
            val name = String(bytes, p + 46, nameLen, Charsets.UTF_8)

            if (csize == 0xFFFFFFFFL || usize == 0xFFFFFFFFL || localOffset == 0xFFFFFFFFL) {
                var e = p + 46 + nameLen
                val end = e + extraLen
                while (e + 4 <= end) {
                    val id = u16(bytes, e)
                    val size = u16(bytes, e + 2)
                    if (id == 0x0001) {
                        var q = e + 4
                        if (usize == 0xFFFFFFFFL) { usize = u64(bytes, q); q += 8 }
                        if (csize == 0xFFFFFFFFL) { csize = u64(bytes, q); q += 8 }
                        if (localOffset == 0xFFFFFFFFL) { localOffset = u64(bytes, q) }
                        break
                    }
                    e += 4 + size
                }
            }

            out += Entry(name, method, csize, usize, localOffset)
            p += 46 + nameLen + extraLen + commentLen
        }
        return out
    }

    fun read(bytes: ByteArray, entry: Entry): ByteArray {
        val lp = entry.localHeaderOffset.toInt()
        if (lp + 30 > bytes.size || u32(bytes, lp) != 0x04034b50L) return ByteArray(0)
        val nameLen = u16(bytes, lp + 26)
        val extraLen = u16(bytes, lp + 28)
        val start = lp + 30 + nameLen + extraLen
        val size = entry.compressedSize.toInt()
        if (size <= 0 || start + size > bytes.size) return ByteArray(0)
        if (entry.method == 0) return bytes.copyOfRange(start, start + size)

        val out = ByteArray(entry.size.toInt())
        val inflater = Inflater(true)
        try {
            inflater.setInput(bytes, start, size)
            var off = 0
            while (off < out.size) {
                val n = inflater.inflate(out, off, out.size - off)
                if (n == 0) break
                off += n
            }
            return if (off == out.size) out else out.copyOf(off)
        } finally {
            inflater.end()
        }
    }

    private fun findEocd(bytes: ByteArray): Int? {
        val from = maxOf(0, bytes.size - 66_000)
        var i = bytes.size - 22
        while (i >= from) {
            if (u32(bytes, i) == 0x06054b50L) return i
            i--
        }
        return null
    }

    private fun u16(b: ByteArray, i: Int): Int {
        if (i + 2 > b.size) return 0
        return (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8)
    }

    private fun u32(b: ByteArray, i: Int): Long {
        if (i + 4 > b.size) return 0
        return ((b[i].toLong() and 0xFF)) or
            ((b[i + 1].toLong() and 0xFF) shl 8) or
            ((b[i + 2].toLong() and 0xFF) shl 16) or
            ((b[i + 3].toLong() and 0xFF) shl 24)
    }

    private fun u64(b: ByteArray, i: Int): Long {
        if (i + 8 > b.size) return 0
        var v = 0L
        for (k in 7 downTo 0) {
            v = (v shl 8) or (b[i + k].toLong() and 0xFF)
        }
        return v
    }
}
