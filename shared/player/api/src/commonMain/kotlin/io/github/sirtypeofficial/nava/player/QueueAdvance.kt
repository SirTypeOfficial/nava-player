// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import io.github.sirtypeofficial.nava.model.CopyId

enum class QueueEndKind {
    /** Repeat one: stay on this item. */
    RepeatCurrent,

    /** Move to the next queued item. */
    Advance,

    /** Repeat all: wrap to the first item. */
    Wrap,

    /** Autoplay is on and the queue is finished. The service may append one next-up track. */
    FillNextUp,

    /** Pause. Autoplay is off, or stop-at-end fired. */
    Stop,
}

data class QueueEndDecision(
    val kind: QueueEndKind,
    val index: Int,
    val clearStopAtEnd: Boolean,
)

/** What gapless playback should prepare after the current item. */
sealed interface GaplessSuccessor {
    data class Index(val index: Int) : GaplessSuccessor

    /** Autoplay may resolve a track that is not in the queue yet. */
    data object NextUp : GaplessSuccessor

    data object None : GaplessSuccessor
}

data class QueuePlaylistDraft(
    val name: String,
    val copyIds: List<CopyId>,
)

/**
 * What happens when the current item finishes or the user skips.
 * [skipping] is true for an explicit next, which leaves Repeat One.
 * Stop-at-end beats repeat-all and autoplay, then clears so it fires once.
 */
fun decideTrackEnd(
    currentIndex: Int,
    lastIndex: Int,
    repeat: RepeatMode,
    autoplay: Boolean,
    stopAtEnd: Boolean,
    skipping: Boolean,
): QueueEndDecision {
    if (currentIndex < 0 || lastIndex < 0) {
        return QueueEndDecision(QueueEndKind.Stop, -1, clearStopAtEnd = stopAtEnd)
    }
    if (repeat == RepeatMode.One && !skipping) {
        return QueueEndDecision(QueueEndKind.RepeatCurrent, currentIndex, clearStopAtEnd = false)
    }
    if (currentIndex < lastIndex) {
        return QueueEndDecision(QueueEndKind.Advance, currentIndex + 1, clearStopAtEnd = false)
    }
    if (stopAtEnd) {
        return QueueEndDecision(QueueEndKind.Stop, currentIndex, clearStopAtEnd = true)
    }
    if (repeat == RepeatMode.All) {
        return QueueEndDecision(QueueEndKind.Wrap, 0, clearStopAtEnd = false)
    }
    if (autoplay) {
        return QueueEndDecision(QueueEndKind.FillNextUp, currentIndex, clearStopAtEnd = false)
    }
    return QueueEndDecision(QueueEndKind.Stop, currentIndex, clearStopAtEnd = false)
}

/**
 * The item to prepare while the current one plays.
 * Repeat one prepares nothing else. Stop-at-end on the last item prepares nothing.
 * Autoplay off at the end of the context prepares nothing. Autoplay on reports [GaplessSuccessor.NextUp]
 * so a caller can resolve one track; this function does not invent an id.
 */
fun gaplessSuccessor(
    currentIndex: Int,
    lastIndex: Int,
    repeat: RepeatMode,
    autoplay: Boolean,
    stopAtEnd: Boolean,
): GaplessSuccessor {
    if (currentIndex < 0 || lastIndex < 0 || repeat == RepeatMode.One) return GaplessSuccessor.None
    if (currentIndex < lastIndex) return GaplessSuccessor.Index(currentIndex + 1)
    if (stopAtEnd) return GaplessSuccessor.None
    if (repeat == RepeatMode.All) return GaplessSuccessor.Index(0)
    if (autoplay) return GaplessSuccessor.NextUp
    return GaplessSuccessor.None
}

/** Visible order after the current item. This is the playlist Save writes. */
fun upcomingPlaylistIds(entries: List<QueueEntry>, currentIndex: Int): List<CopyId> {
    if (currentIndex < 0) return emptyList()
    return entries.drop(currentIndex + 1).map { it.copyId }
}

fun queuePlaylistDraft(
    contextLabel: String?,
    fallbackName: String,
    entries: List<QueueEntry>,
    currentIndex: Int,
): QueuePlaylistDraft? {
    val ids = upcomingPlaylistIds(entries, currentIndex)
    if (ids.isEmpty()) return null
    val name = contextLabel?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackName
    return QueuePlaylistDraft(name, ids)
}

/** Drops context rows after the current item. The current row and the user-queue zone stay. */
fun withoutUpcomingContext(entries: List<QueueEntry>, currentIndex: Int): List<QueueEntry> {
    if (currentIndex < 0) return entries
    return entries.filterIndexed { index, entry ->
        index <= currentIndex || entry.origin != QueueOrigin.Context
    }
}
