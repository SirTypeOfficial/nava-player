// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.local.UNKNOWN_GROUP_KEY
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET

/**
 * One artist read from a credit string.
 *
 * [name] keeps the casing and ZWNJ of the source after track numbers and site tags are removed.
 * [groupKey] is the identity: case, extra whitespace, Arabic/Persian letter forms, and ZWNJ do not
 * create a second artist. [libraryId] is `artist:` plus that key, and it is what the Artists list
 * and artist detail use.
 */
data class ParsedArtist(
    val name: String,
    val groupKey: String,
) {
    val libraryId: String get() = ArtistNameParser.libraryId(groupKey)
}

/**
 * Reads artist credits at display time. Stored tags and files are not rewritten.
 *
 * A blank credit, `<unknown>`, or a credit that is only a site tag yields an empty list.
 * [interpret] is the same, except the internal unknown-credit sentinel stays one artist so
 * untagged files still share a bucket.
 *
 * False-positive policy (what is intentionally not split or not stripped):
 * - A solidus is never a collaboration. `AC/DC` and `AC / DC` are one artist, and those two
 *   spellings share one id.
 * - `x` splits only as its own word with spaces on both sides (`Ada x Bob`). `Fox`, `Relax`,
 *   and `2Pac` stay whole.
 * - `&` splits `Ada & Bob`. It does not split a name on the compound list. That list is only
 *   `Simon & Garfunkel` (also written `Simon and Garfunkel`). Any other ampersand is a
 *   collaboration. The word `and` is not a separator, so `Ada and Bob` stays one credit.
 * - A side with fewer than two letters is not its own artist. `R & B` and `A, B` stay whole.
 * - Persian `و` splits only as its own word between two names (`آدا و بابک`). It does not split
 *   inside a word (`جواد`).
 * - A comma (including `،`) splits when both sides have at least two letters. `Smith, John` and
 *   `Tyler, The Creator` become two artists. That is accepted.
 * - A leading track index is 1–3 digits (Latin or Persian) followed by `.`, `)`, or a hyphen
 *   that has a space on at least one side: `01.Sepehr Khalse`, `01 - Sepehr`, `1) Sepehr`.
 *   `21 Savage`, `10cc`, `2Pac`, and `Jay-Z` are not indexes.
 * - A tight hyphen is part of the name. Site tags that sit after a separator are removed, including
 *   ` - نیک موزیک`, `(www.x.com)`, `@site`, and the Persian music-site list in this file.
 *   `Rock - Live` is not a site tag and stays.
 */
object ArtistNameParser {
    fun libraryId(groupKey: String): String = "artist:$groupKey"

    fun parse(raw: String?): List<ParsedArtist> {
        if (raw.isNullOrEmpty() || raw == UNKNOWN_CREDIT_BUCKET) return emptyList()
        val cleaned = DisplayMetadataNormalizer.clean(raw)
        if (cleaned.isEmpty() || cleaned == UNKNOWN_CREDIT_BUCKET) return emptyList()
        val prepared = prepare(cleaned)
        if (prepared.isEmpty()) return emptyList()
        return splitCredits(prepared).mapNotNull { part ->
            val ready = prepare(part)
            if (ready.isEmpty()) return@mapNotNull null
            val key = groupKey(ready)
            if (key.isEmpty()) null else ParsedArtist(ready, key)
        }.distinctBy { it.groupKey }
    }

    fun interpret(raw: String?): List<ParsedArtist> {
        if (raw == UNKNOWN_CREDIT_BUCKET) {
            return listOf(ParsedArtist(UNKNOWN_CREDIT_BUCKET, UNKNOWN_GROUP_KEY))
        }
        return parse(raw)
    }

    /** Joined credit for a subtitle. The unknown sentinel is preserved. */
    fun creditLine(raw: String?): String? {
        if (raw == null) return null
        if (raw == UNKNOWN_CREDIT_BUCKET) return raw
        val names = parse(raw).map { it.name }
        if (names.isEmpty()) return null
        return names.joinToString(", ")
    }

    /** Artists shown on a song. The stored sentinel wins over a cleaned empty string. */
    fun creditList(stored: String, shown: String): List<String> = when {
        stored == UNKNOWN_CREDIT_BUCKET -> listOf(UNKNOWN_CREDIT_BUCKET)
        else -> parse(shown).map { it.name }
    }

    /** Artists-list id for the primary credit. Untagged songs keep their stored id. */
    fun primaryLibraryId(stored: String, shown: String, storedId: String?): String? = when {
        stored == UNKNOWN_CREDIT_BUCKET -> storedId
        else -> parse(shown).firstOrNull()?.libraryId
    }

    internal fun groupKey(name: String): String {
        val compound = compoundKey(name)
        if (compound in COMPOUNDS) return TextFold.fold(compound)
        return TextFold.fold(name.replace("\u200C", "").replace("\u200D", ""))
    }

    internal fun displayRank(name: String): Int {
        var upper = false
        var lower = false
        for (ch in name) {
            if (ch.isUpperCase()) upper = true
            if (ch.isLowerCase()) lower = true
        }
        return when {
            upper && lower -> 2
            lower -> 1
            else -> 0
        }
    }

    private fun prepare(raw: String): String {
        var current = collapse(raw)
        repeat(PREPARE_PASSES) {
            val stripped = collapse(
                stripEdges(
                    stripTrailingSite(
                        stripDangling(
                            stripSiteSegments(
                                stripTrackPrefix(stripWrapped(current)),
                            ),
                        ),
                    ),
                ),
            )
            val next = when {
                stripped.isEmpty() || stripped.none { it.isLetter() } || isSite(stripped) -> ""
                else -> stripped
            }
            if (next == current) return current
            current = next
        }
        return current
    }

    private fun splitCredits(text: String): List<String> {
        if (isCompound(text)) return listOf(text)
        val pieces = text.split(FEAT).flatMap { splitGuarded(it, COMMA) }
        return pieces.flatMap { piece ->
            val trimmed = piece.trim()
            if (trimmed.isEmpty()) {
                emptyList()
            } else if (isCompound(trimmed)) {
                listOf(trimmed)
            } else {
                splitGuarded(trimmed, AMP)
                    .flatMap { splitGuarded(it, SPACED_X) }
                    .flatMap { splitGuarded(it, PERSIAN_AND) }
            }
        }
    }

    private fun splitGuarded(text: String, regex: Regex): List<String> {
        val parts = text.split(regex).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) return listOf(text.trim())
        if (parts.any { letterCount(it) < MIN_NAME_LETTERS }) return listOf(text.trim())
        return parts
    }

    private fun isCompound(text: String): Boolean = compoundKey(text) in COMPOUNDS

    private fun compoundKey(text: String): String =
        text.lowercase()
            .replace("&", " ")
            .replace("\u200C", " ")
            .replace(ENGLISH_AND, " ")
            .replace(WHITESPACE, " ")
            .trim()

    private fun stripTrackPrefix(text: String): String {
        var current = text.trim()
        repeat(TRACK_PASSES) {
            val match = TRACK_PREFIX.find(current) ?: return current
            val next = current.substring(match.range.last + 1).trim()
            if (next.none { it.isLetter() }) return current
            current = next
        }
        return current
    }

    private fun stripWrapped(text: String): String =
        WRAPPED.replace(text) { match ->
            val inner = match.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty()
            if (isWrappedJunk(inner)) " " else match.value
        }

    private fun isWrappedJunk(inner: String): Boolean {
        val trimmed = inner.trim()
        if (trimmed.isEmpty() || trimmed.none { it.isLetter() }) return true
        if (isSite(trimmed)) return true
        if (trimmed.contains('@') || trimmed.contains("www.", ignoreCase = true)) return true
        return DOMAIN_LIKE.containsMatchIn(trimmed)
    }

    private fun stripSiteSegments(text: String): String {
        val parts = text.split(SEGMENT_BREAK).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size <= 1) return text
        val kept = parts.filter { part -> part.any { it.isLetter() } && !isSite(part) }
        if (kept.size == parts.size) return text
        return kept.joinToString(" - ")
    }

    private fun stripTrailingSite(text: String): String {
        val match = TRAILING_SITE.find(text) ?: return text
        val next = text.removeRange(match.range).trim()
        if (next.none { it.isLetter() }) return ""
        return next
    }

    private fun stripDangling(text: String): String =
        text.replace(DANGLING_OPEN, "").replace(DANGLING_CLOSE, "").trim()

    private fun stripEdges(text: String): String =
        text.trim { it.isWhitespace() || it in EDGE }

    private fun isSite(segment: String): Boolean {
        val key = siteKey(segment)
        if (key.isEmpty()) return false
        if (key in SITE_KEYS) return true
        return DOMAIN_LIKE.matches(segment.trim())
    }

    private fun siteKey(raw: String): String =
        raw.replace("\u200C", "")
            .replace("\u200D", "")
            .lowercase()
            .replace(WHITESPACE, " ")
            .trim()

    private fun letterCount(text: String): Int = text.count { it.isLetter() }

    private fun collapse(text: String): String = text.replace(WHITESPACE, " ").trim()

    private val COMPOUNDS = setOf("simon garfunkel")

    private val SITE_PHRASES = listOf(
        "نیک موزیک",
        "نیکموزیک",
        "آپ موزیک",
        "آپموزیک",
        "موزیکفا",
        "موزیک فا",
        "موزیکدل",
        "موزیک دل",
        "نکس وان موزیک",
        "نکسوان موزیک",
        "آوانگ موزیک",
        "سخا موزیک",
        "گندم موزیک",
        "شهاب موزیک",
        "باران موزیک",
        "موزیک باران",
        "نوا موزیک",
        "نواهنگ",
        "دانلود آهنگ",
        "آهنگ جدید",
        "nikmusic",
        "nik music",
        "upmusic",
        "musicfa",
        "musicdel",
        "nex1music",
        "bargmusic",
        "mytehsong",
        "myteh song",
        "dlmusics",
        "avangmusic",
        "sakhamusic",
        "radiojavan",
        "radio javan",
        "beeptunes",
        "navahang",
        "golsarmusic",
    )

    private val SITE_KEYS: Set<String> by lazy { SITE_PHRASES.map(::siteKey).toSet() }

    private val TRACK_PREFIX = Regex(
        """^[0-9\u0660-\u0669\u06F0-\u06F9]{1,3}(?:\s*[.)]\s*|\s+-\s*|\s*-\s+)""",
    )
    private val FEAT = Regex(
        """(?i)\s+featuring\s+|\s+feat\.\s*|\s+ft\.\s*|\s+feat\s+|\s+ft\s+""",
    )
    private val COMMA = Regex("""\s*[,،]\s*""")
    private val AMP = Regex("""\s+[&＆]\s+""")
    private val SPACED_X = Regex("""(?i)\s+[x×]\s+""")
    private val PERSIAN_AND = Regex("""\s+و\s+""")
    private val SEGMENT_BREAK = Regex("""\s+[-–—|]\s*|\s*[-–—|]\s+|\s*\|\s*""")
    private val WRAPPED = Regex("""\(([^)]*)\)|\[([^\]]*)\]|\{([^{}]*)\}""")
    private val ENGLISH_AND = Regex("""\band\b""")
    private val WHITESPACE = Regex("""\s+""")
    private val DANGLING_OPEN = Regex("""\s*[(\[{]\s*$""")
    private val DANGLING_CLOSE = Regex("""^\s*[)\]}]\s*""")
    private val DOMAIN_LIKE = Regex(
        """(?i)^(?:https?://|www\.)?\S+\.(?:com|net|org|ir|biz|info|me|xyz|ru|co|tv|pw|cc|io|fm|app|site|online|music)\b.*$""",
    )
    private val TRAILING_SITE: Regex = Regex(
        SITE_PHRASES.sortedByDescending { it.length }.joinToString("|") { phrase ->
            """(?:^|[\s\u200c]*[-–—|]\s*|\s+)${flexible(phrase)}\s*$"""
        },
        RegexOption.IGNORE_CASE,
    )
    private val EDGE = charArrayOf('-', '_', ':', '|', '/')

    private fun flexible(phrase: String): String =
        phrase.split(' ').joinToString("""[\s\u200c]+""") { token ->
            token.map { ch -> Regex.escape(ch.toString()) }.joinToString("""\u200c?""")
        }

    private const val MIN_NAME_LETTERS = 2
    private const val PREPARE_PASSES = 3
    private const val TRACK_PASSES = 3
}
