// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Compact owner-facing debug log (Settings > Debug log). Only errors, crashes and a few targeted diagnostics for bugs
 * that came back several times. NEVER one line per indexed or played song.
 * Line format: `E 18:34 PLR01 queue empty` (level, HH:mm, code, short message), `x3` appended for repeats.
 * At most [cap] lines (oldest dropped). Saved to [file] on every write so it survives a crash.
 */
class DebugLog(
    private val file: File?,
    private val cap: Int = DEFAULT_CAP,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: TimeZone = TimeZone.getDefault(),
    loadOnCaller: Boolean = true,
) {
    data class Entry(val level: Char, val atMs: Long, val code: String, val message: String, val count: Int)

    private val entries = ArrayDeque<Entry>()
    private var loaded = false

    init {
        if (file == null || loadOnCaller) {
            load()
            loaded = true
        } else {
            Thread({
                synchronized(this@DebugLog) { ensureLoaded() }
            }, "nava-debug-log").apply { isDaemon = true }.start()
        }
    }

    @Synchronized
    fun error(code: String, message: String) = add('E', code, message)

    @Synchronized
    fun warn(code: String, message: String) = add('W', code, message)

    @Synchronized
    fun crash(code: String, error: Throwable) {
        val top = error.stackTrace.firstOrNull { it.className.startsWith("io.github.sirtypeofficial") }
            ?: error.stackTrace.firstOrNull()
        val where = top?.let { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }.orEmpty()
        add('C', code, "${error.javaClass.simpleName}: ${error.message.orEmpty()} @$where")
    }

    @Synchronized
    fun lines(): List<String> {
        ensureLoaded()
        return entries.map(::format)
    }

    /** Everything as one block for the Copy button. */
    @Synchronized
    fun text(): String = lines().joinToString("\n")

    @Synchronized
    fun clear() {
        ensureLoaded()
        entries.clear()
        save()
    }

    /** Caller must already hold the instance lock. */
    private fun ensureLoaded() {
        if (loaded) return
        load()
        loaded = true
    }

    private fun add(level: Char, code: String, message: String) {
        ensureLoaded()
        val safeCode = clean(code, 8).ifEmpty { "GEN00" }
        val safeMessage = clean(scrub(message), MAX_MESSAGE)
        val now = clock()
        val last = entries.lastOrNull()
        if (last != null && last.level == level && last.code == safeCode && last.message == safeMessage) {
            entries.removeLast()
            entries.addLast(last.copy(atMs = now, count = last.count + 1))
        } else {
            entries.addLast(Entry(level, now, safeCode, safeMessage, 1))
            while (entries.size > cap) entries.removeFirst()
        }
        save()
    }

    private fun format(entry: Entry): String {
        val time = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = zone }.format(Date(entry.atMs))
        val repeat = if (entry.count > 1) " x${entry.count}" else ""
        return "${entry.level} $time ${entry.code} ${entry.message}$repeat"
    }

    private fun save() {
        val target = file ?: return
        runCatching {
            target.parentFile?.mkdirs()
            val body = entries.joinToString("\n") { e ->
                listOf(e.level.toString(), e.atMs.toString(), e.code, e.count.toString(), e.message).joinToString("\t")
            }
            val tmp = File(target.path + ".tmp")
            tmp.writeText(body)
            if (!tmp.renameTo(target)) {
                target.writeText(body)
                tmp.delete()
            }
        }
    }

    private fun load() {
        val source = file ?: return
        runCatching {
            if (!source.exists()) return
            source.readLines().takeLast(cap).forEach { line ->
                val parts = line.split('\t', limit = 5)
                if (parts.size == 5) {
                    val level = parts[0].firstOrNull() ?: return@forEach
                    val at = parts[1].toLongOrNull() ?: return@forEach
                    val count = parts[3].toIntOrNull() ?: 1
                    entries.addLast(Entry(level, at, parts[2], parts[4], count.coerceAtLeast(1)))
                }
            }
        }
    }

    companion object {
        const val DEFAULT_CAP: Int = 200
        const val MAX_MESSAGE: Int = 160

        /** Removes control/bidi characters and new lines; caps the length. */
        fun clean(text: String, max: Int): String {
            val out = StringBuilder()
            for (char in text) {
                if (out.length >= max) break
                when {
                    char == '\n' || char == '\r' || char == '\t' -> out.append(' ')
                    char.isISOControl() -> Unit
                    char in '\u200e'..'\u200f' || char in '\u202a'..'\u202e' || char in '\u2066'..'\u2069' -> Unit
                    else -> out.append(char)
                }
            }
            return out.toString().trim()
        }

        private val PATH = Regex("""(/storage/|/sdcard/|/data/)[^\s,;:)]*""")
        private val SECRET = Regex("""(?i)(api_?hash|api_?id|token|password|key)\s*[=:]\s*\S+""")
        private val LONG_HEX = Regex("""\b[0-9a-fA-F]{24,}\b""")

        /** No file paths, keys or tokens in a log the owner pastes into a chat. */
        fun scrub(text: String): String = text
            .replace(PATH) { m -> "<path>/" + m.value.substringAfterLast('/').take(24) }
            .replace(SECRET) { m -> m.groupValues[1] + "=<hidden>" }
            .replace(LONG_HEX, "<hex>")
    }
}
