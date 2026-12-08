// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

/**
 * One list's sort. Persisted by its [ListSortKeys] value.
 * Text order goes through a [TrackCollator] (the platform collator, secondary strength).
 * Arabic ي / ك are folded to Persian ی / ک before that collator runs.
 */
enum class ListSortField {
    Title,
    Artist,
    Album,
    DateAdded,
    PlayCount,
    Duration,
    LastPlayed,
    FileName,
    Folder,
}

data class ListSort(
    val field: ListSortField = ListSortField.Title,
    val descending: Boolean = false,
) {
    fun token(): String = "${field.storageKey()}:${if (descending) "desc" else "asc"}"
}

fun ListSortField.storageKey(): String = when (this) {
    ListSortField.Title -> "title"
    ListSortField.Artist -> "artist"
    ListSortField.Album -> "album"
    ListSortField.DateAdded -> "date_added"
    ListSortField.PlayCount -> "play_count"
    ListSortField.Duration -> "duration"
    ListSortField.LastPlayed -> "last_played"
    ListSortField.FileName -> "file_name"
    ListSortField.Folder -> "folder"
}

fun listSortFieldOf(value: String?): ListSortField = when (value) {
    "artist" -> ListSortField.Artist
    "album" -> ListSortField.Album
    "date_added" -> ListSortField.DateAdded
    "play_count" -> ListSortField.PlayCount
    "duration" -> ListSortField.Duration
    "last_played" -> ListSortField.LastPlayed
    "file_name" -> ListSortField.FileName
    "folder" -> ListSortField.Folder
    else -> ListSortField.Title
}

fun listSortOfToken(token: String?): ListSort? {
    if (token.isNullOrBlank()) return null
    val split = token.lastIndexOf(':')
    if (split <= 0) return null
    val fieldKey = token.substring(0, split)
    val direction = token.substring(split + 1)
    if (direction != "asc" && direction != "desc") return null
    val known = when (fieldKey) {
        "title", "artist", "album", "date_added", "play_count",
        "duration", "last_played", "file_name", "folder",
        -> true
        else -> false
    }
    if (!known) return null
    return ListSort(listSortFieldOf(fieldKey), direction == "desc")
}

/** Keys stored in DataStore. One sort per list, including each album and each playlist. */
object ListSortKeys {
    const val SONGS: String = "songs"
    const val ALBUMS: String = "albums"
    const val ARTISTS: String = "artists"
    const val FOLDERS: String = "folders"
    const val PLAYLISTS: String = "playlists"

    fun album(id: String): String = "album:$id"

    fun artist(id: String): String = "artist:$id"

    fun playlist(id: String): String = "playlist:$id"

    fun folder(path: String): String = "folder:$path"

    fun smart(route: String): String = "smart:$route"
}

/** Fields the comparator can see. Missing play facts stay null so they sort last. */
data class SortableTrack(
    val id: String,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val dateAddedMs: Long = 0L,
    val durationMs: Long = 0L,
    val fileName: String = "",
    val folder: String = "",
    val playCount: Long? = null,
    val lastPlayedAtMs: Long? = null,
)

fun interface TrackCollator {
    fun compare(left: String, right: String): Int
}

fun sortTracks(
    tracks: List<SortableTrack>,
    sort: ListSort,
    collator: TrackCollator,
): List<SortableTrack> {
    if (tracks.size < 2) return tracks
    return tracks.sortedWith { left, right -> compareTracks(left, right, sort, collator) }
}

fun compareTracks(
    left: SortableTrack,
    right: SortableTrack,
    sort: ListSort,
    collator: TrackCollator,
): Int {
    return when (sort.field) {
        ListSortField.PlayCount -> compareStat(
            left.playCount,
            right.playCount,
            sort.descending,
            left,
            right,
            collator,
        )
        ListSortField.LastPlayed -> compareStat(
            left.lastPlayedAtMs,
            right.lastPlayedAtMs,
            sort.descending,
            left,
            right,
            collator,
        )
        else -> {
            val primary = when (sort.field) {
                ListSortField.Title -> collator.compare(left.title, right.title)
                ListSortField.Artist -> collator.compare(left.artist, right.artist)
                ListSortField.Album -> collator.compare(left.album, right.album)
                ListSortField.DateAdded -> left.dateAddedMs.compareTo(right.dateAddedMs)
                ListSortField.Duration -> left.durationMs.compareTo(right.durationMs)
                ListSortField.FileName -> naturalFileOrder(left.fileName, right.fileName, collator)
                ListSortField.Folder -> {
                    val folders = collator.compare(left.folder, right.folder)
                    if (folders != 0) folders else naturalFileOrder(left.fileName, right.fileName, collator)
                }
                ListSortField.PlayCount, ListSortField.LastPlayed -> 0
            }
            if (sort.descending) -primary else primary
        }
    }
}

/**
 * Ye/kaf folding plus bidi and NUL stripped, then the platform collator.
 * The collator supplies letter order, including Persian when the locale does.
 */
fun collationKey(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        if (ch == '\u0000' || ch.isISOControl()) continue
        if (ch == '\u200E' || ch == '\u200F' || ch == '\u200C' || ch == '\u200D') continue
        if (ch == '\u202A' || ch == '\u202B' || ch == '\u202C' || ch == '\u202D' || ch == '\u202E') continue
        if (ch == '\u2066' || ch == '\u2067' || ch == '\u2068' || ch == '\u2069') continue
        append(
            when (ch) {
                'ي', 'ى', 'ئ' -> 'ی'
                'ك' -> 'ک'
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة', 'ۀ' -> 'ه'
                'ؤ' -> 'و'
                else -> ch
            },
        )
    }
}

/**
 * Digit runs compare as numbers (`track2` before `track10`). Other characters use [collator].
 */
fun naturalFileOrder(left: String, right: String, collator: TrackCollator): Int {
    var i = 0
    var j = 0
    while (i < left.length && j < right.length) {
        val ca = left[i]
        val cb = right[j]
        if (ca.isDigit() && cb.isDigit()) {
            val aZero = i
            val bZero = j
            while (i < left.length && left[i] == '0') i++
            while (j < right.length && right[j] == '0') j++
            val aNum = i
            val bNum = j
            while (i < left.length && left[i].isDigit()) i++
            while (j < right.length && right[j].isDigit()) j++
            val aLen = i - aNum
            val bLen = j - bNum
            if (aLen != bLen) return aLen - bLen
            for (k in 0 until aLen) {
                val cmp = left[aNum + k].compareTo(right[bNum + k])
                if (cmp != 0) return cmp
            }
            val zeroCmp = (aNum - aZero) - (bNum - bZero)
            if (zeroCmp != 0) return zeroCmp
        } else {
            val cmp = collator.compare(ca.toString(), cb.toString())
            if (cmp != 0) return cmp
            i++
            j++
        }
    }
    return (left.length - i) - (right.length - j)
}

private fun <T : Comparable<T>> compareStat(
    leftValue: T?,
    rightValue: T?,
    descending: Boolean,
    left: SortableTrack,
    right: SortableTrack,
    collator: TrackCollator,
): Int {
    val cmp = when {
        leftValue == null && rightValue == null -> 0
        leftValue == null -> 1
        rightValue == null -> -1
        else -> {
            val raw = leftValue.compareTo(rightValue)
            if (descending) -raw else raw
        }
    }
    if (cmp != 0) return cmp
    return collator.compare(left.title, right.title)
}
