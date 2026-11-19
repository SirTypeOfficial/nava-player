// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

/**
 * Display, search, and duplicate-key form of a title, artist, or album.
 * The stored tag and the audio file are left unchanged.
 */
object DisplayMetadataNormalizer {
    fun clean(raw: String?): String {
        if (raw == null) return ""
        if (raw == UNKNOWN_CREDIT_BUCKET) return raw
        val safe = MetadataSanitizer.text(raw)
        var text = buildString(raw.length) {
            for (ch in safe) {
                when (ch) {
                    'ي', 'ى' -> append('ی')
                    'ك' -> append('ک')
                    '\u00A0', '\u2009', '\u202F', '\uFEFF' -> append(' ')
                    else -> append(ch)
                }
            }
        }
        if (text.equals("<unknown>", ignoreCase = true)) return ""
        var passes = 4
        while (passes > 0) {
            passes -= 1
            val next = text
                .replace(URL, " ")
                .replace(DOMAIN, " ")
                .replace(HANDLE, " ")
                .replace(TELEGRAM_AD, " ")
                .replace(EMPTY_WRAPPED, " ")
                .replace(PIPES, " ")
                .replace(COLON_RUN, " ")
                .replace(UNDERSCORE_RUN, " ")
                .replace(TRAILING_AUDIO_EXT, "")
            if (next == text) break
            text = next
        }
        text = text.replace(SPACES, " ").trim { it.isWhitespace() || it in EDGE }
        if (text.none { it.isLetter() }) return ""
        return text
    }

    fun present(title: String?, artist: String?, album: String?, fileName: String?): PresentedMetadata {
        val file = fileCredit(fileName)
        return PresentedMetadata(
            title = prefer(title, file.title),
            artist = prefer(artist, file.artist),
            album = prefer(album, ""),
        )
    }

    fun fileCredit(fileName: String?): FileCredit {
        val stem = fileStem(fileName)
        if (stem.isEmpty()) return FileCredit("", "")
        val parts = FILE_SPLIT.split(stem, limit = 2)
        if (parts.size == 2) {
            val artist = clean(parts[0])
            val title = clean(parts[1])
            if (artist.isNotEmpty() && title.isNotEmpty()) return FileCredit(artist, title)
        }
        return FileCredit("", clean(stem))
    }

    fun artistParts(raw: String?): List<String> {
        val cleaned = clean(raw)
        if (cleaned.isEmpty() || cleaned == UNKNOWN_CREDIT_BUCKET) return emptyList()
        return cleaned.split(ARTIST_SPLIT)
            .map { it.trim() }
            .filter { part -> part.isNotEmpty() && part.any { it.isLetter() } }
    }

    fun searchKey(raw: String?): String {
        if (raw == UNKNOWN_CREDIT_BUCKET) return TextFold.fold(raw)
        return TextFold.fold(clean(raw))
    }

    private fun prefer(raw: String?, fallback: String): String {
        if (raw == UNKNOWN_CREDIT_BUCKET) return UNKNOWN_CREDIT_BUCKET
        val credit = mediaCreditOrNull(raw)
        if (credit == UNKNOWN_CREDIT_BUCKET) return UNKNOWN_CREDIT_BUCKET
        val cleaned = clean(credit)
        if (cleaned.isNotEmpty()) return cleaned
        return clean(fallback)
    }

    private fun fileStem(fileName: String?): String {
        if (fileName.isNullOrBlank()) return ""
        val base = fileName.substringBefore('?').substringAfterLast('/').substringAfterLast('\\').trim()
        if (base.isEmpty()) return ""
        val dot = base.lastIndexOf('.')
        if (dot <= 0) return base
        val ext = base.substring(dot + 1)
        return if (ext.length in 1..5 && ext.none { it.isWhitespace() }) base.substring(0, dot).trim() else base
    }

    private val URL = Regex("""(?i)\b(?:https?://|www\.|t\.me/)\S+""")
    private val DOMAIN = Regex(
        """(?i)(?<![\p{L}\p{N}])[\p{L}\p{N}][\p{L}\p{N}\-]{0,62}\.""" +
            """(?:com|net|org|biz|info|ir|me|xyz|ru|co|tv|pw|cc|ws|su|in|tk|ml|ga|cf|gq|to|ly|""" +
            """app|site|online|io|club|live|download|music|audio|fm|am|gl|link|click|page|top|vip|""" +
            """icu|pro|mobi|name|space|website|uno|win|shop|store|blog)\b""",
    )
    private val HANDLE = Regex("""@[A-Za-z0-9_]{2,}""")
    private val TELEGRAM_AD = Regex("""(?i)(?<![\p{L}\p{N}])(?:telegram|تلگرام|کانال|چنل)(?![\p{L}\p{N}])""")
    private val EMPTY_WRAPPED = Regex(
        """\[[^\p{L}\p{N}]*\]|\([^\p{L}\p{N}]*\)|\{[^\p{L}\p{N}]*\}|<[^>\p{L}\p{N}]*>""",
    )
    private val PIPES = Regex("""\|+""")
    private val COLON_RUN = Regex(""":{2,}""")
    private val UNDERSCORE_RUN = Regex("""_{2,}""")
    private val TRAILING_AUDIO_EXT = Regex("""(?i)\.(?:mp3|flac|m4a|aac|ogg|opus|wav|aiff|alac|wma|ape)$""")
    private val SPACES = Regex("""\s+""")
    private val FILE_SPLIT = Regex("""\s+-\s+|_-_|\s+[–—]\s+""")
    private val ARTIST_SPLIT = Regex(
        """\s+(?:feat\.?|ft\.?|featuring|&)\s+|\s*[,،]\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val EDGE = charArrayOf('-', '_', ':', '|', '/')
}

data class PresentedMetadata(val title: String, val artist: String, val album: String)

data class FileCredit(val artist: String, val title: String)
