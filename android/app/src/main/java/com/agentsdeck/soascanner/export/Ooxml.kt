package com.agentsdeck.soascanner.export

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal object Xml {
    /** Escape teks untuk konten XML; newline/tab jadi spasi, kontrol lain dibuang. */
    fun esc(value: String): String = buildString {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\n', '\r', '\t' -> append(' ')
                else -> if (ch.code >= 32) append(ch)
            }
        }
    }
}

internal fun writeZip(out: OutputStream, entries: List<Pair<String, String>>) {
    val zip = ZipOutputStream(out)
    try {
        for ((name, content) in entries) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
    } finally {
        zip.close()
    }
}

internal fun clip(value: String, max: Int): String {
    val clean = value.replace("\n", " ").trim()
    return if (clean.length <= max) clean else clean.take(max - 1) + "…"
}
