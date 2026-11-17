// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import io.github.sirtypeofficial.nava.model.mediaCreditOrNull

const val UNKNOWN_GROUP_KEY: String = "unknown"

// Latin separators need spaces on both sides so a letter like "x" is not a split.
// The Persian comma sits against the previous word (آدا، بابک), so space before it is optional.
private val COLLABORATION = Regex(
    """\s+(?:feat\.?|ft\.?|featuring|&|x|/)\s+|\s*،\s*""",
    RegexOption.IGNORE_CASE,
)
private val SPACES = Regex("""\s+""")
private val TELEGRAM_ALBUM_SUFFIX = Regex(
    """\s*(?:\((?:telegram)\)|\[(?:telegram)\]|[-|]\s*telegram)\s*$""",
    RegexOption.IGNORE_CASE,
)

data class EmbeddedTags(
    val title: String? = null,
    val artist: String? = null,
    val albumArtist: String? = null,
    val album: String? = null,
    val trackNumber: Int? = null,
    val year: Int? = null,
    val durationMs: Long = 0,
)

data class OrganisedTrack(
    val title: String,
    val artistDisplay: String,
    val primaryArtist: String?,
    val featuredArtists: List<String>,
    val album: String?,
    val unknown: Boolean,
    val artistGroupKey: String,
    val albumGroupKey: String,
    val trackNumber: Int? = null,
    val year: Int? = null,
)

data class ArtistSplit(
    val primary: String?,
    val featured: List<String>,
    val groupKey: String,
)

fun collapseWhitespace(value: String): String = value.trim().replace(SPACES, " ")

fun splitArtistCredit(raw: String?): ArtistSplit {
    val cleaned = mediaCreditOrNull(raw)?.let(::collapseWhitespace)
    if (cleaned.isNullOrEmpty()) return ArtistSplit(null, emptyList(), UNKNOWN_GROUP_KEY)
    val parts = cleaned.split(COLLABORATION).map(::collapseWhitespace).filter { it.isNotEmpty() }
    if (parts.isEmpty()) return ArtistSplit(null, emptyList(), UNKNOWN_GROUP_KEY)
    val primary = parts.first()
    return ArtistSplit(
        primary = primary,
        featured = parts.drop(1).distinct(),
        groupKey = TextFold.fold(primary).ifBlank { UNKNOWN_GROUP_KEY },
    )
}

/** Drops a trailing Telegram marker. A title that merely contains the word is kept. */
fun normalizeAlbumName(raw: String?): String? {
    val cleaned = mediaCreditOrNull(raw)?.let(::collapseWhitespace) ?: return null
    val stripped = cleaned.replace(TELEGRAM_ALBUM_SUFFIX, "").trim()
    return stripped.ifBlank { cleaned }
}

fun mostCommonCasing(names: List<String>): String {
    val cleaned = names.map(::collapseWhitespace).filter { it.isNotEmpty() }
    if (cleaned.isEmpty()) return ""
    val counts = cleaned.groupingBy { it }.eachCount()
    return counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { cleaned.indexOf(it.key) })
        .first()
        .key
}

fun organiseExternalTrack(fileName: String, tags: EmbeddedTags): OrganisedTrack {
    val titleTag = mediaCreditOrNull(tags.title)
    val artistTag = mediaCreditOrNull(tags.artist)
    val albumArtistTag = mediaCreditOrNull(tags.albumArtist)
    val albumTag = normalizeAlbumName(tags.album)
    val untagged = titleTag == null && artistTag == null && albumArtistTag == null && albumTag == null
    val title = titleTag?.let(::collapseWhitespace)
        ?: titleFromFileName(fileName).ifBlank { fileName.substringAfterLast('/').ifBlank { fileName } }
    if (untagged) {
        return OrganisedTrack(
            title = title,
            artistDisplay = UNKNOWN_CREDIT_BUCKET,
            primaryArtist = null,
            featuredArtists = emptyList(),
            album = UNKNOWN_CREDIT_BUCKET,
            unknown = true,
            artistGroupKey = UNKNOWN_GROUP_KEY,
            albumGroupKey = UNKNOWN_GROUP_KEY,
            trackNumber = tags.trackNumber,
            year = tags.year,
        )
    }
    val split = splitArtistCredit(artistTag)
    val primary = albumArtistTag?.let(::collapseWhitespace) ?: split.primary
    val groupKey = primary?.let { TextFold.fold(it).ifBlank { UNKNOWN_GROUP_KEY } } ?: UNKNOWN_GROUP_KEY
    val featured = split.featured.filterNot { TextFold.fold(it) == groupKey }
    val artistDisplay = when {
        primary == null -> UNKNOWN_CREDIT_BUCKET
        featured.isEmpty() -> primary
        else -> primary + " feat. " + featured.joinToString(", ")
    }
    val albumKey = albumTag?.let { TextFold.fold(it).ifBlank { null } }
    return OrganisedTrack(
        title = title,
        artistDisplay = artistDisplay,
        primaryArtist = primary,
        featuredArtists = featured,
        album = albumTag,
        unknown = primary == null,
        artistGroupKey = groupKey,
        albumGroupKey = albumKey ?: UNKNOWN_GROUP_KEY,
        trackNumber = tags.trackNumber,
        year = tags.year,
    )
}

/** Within one scan, artists that fold together keep the casing that appears most often. */
fun harmoniseArtistCasing(tracks: List<OrganisedTrack>): List<OrganisedTrack> {
    val byKey = tracks.filter { it.primaryArtist != null }.groupBy { it.artistGroupKey }
    val chosen = byKey.mapValues { (_, group) -> mostCommonCasing(group.mapNotNull { it.primaryArtist }) }
    return tracks.map { track ->
        val display = chosen[track.artistGroupKey]
        if (display.isNullOrEmpty() || track.primaryArtist == null || display == track.primaryArtist) track
        else {
            val featured = track.featuredArtists
            val artistDisplay = if (featured.isEmpty()) display else display + " feat. " + featured.joinToString(", ")
            track.copy(primaryArtist = display, artistDisplay = artistDisplay)
        }
    }
}
