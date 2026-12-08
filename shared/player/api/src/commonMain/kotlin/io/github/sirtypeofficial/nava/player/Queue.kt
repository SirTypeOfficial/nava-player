// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors
// Portions derived from GramMusic for iOS (GPL-2.0-or-later), commit 8eb5080 onward.

package io.github.sirtypeofficial.nava.player

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.NavaError
import kotlin.random.Random
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RepeatMode { Off, All, One }

enum class QueueOrigin { Context, UserQueue }

data class QueueEntry(
    val entryId: String,
    val copyId: CopyId,
    val origin: QueueOrigin,
)

data class PlayRequest(
    val copyIds: List<CopyId>,
    val startIndex: Int,
    val contextLabel: String?,
    val shuffle: Boolean,
    val context: QueueContext? = null,
)

data class PlayerState(
    val queue: List<QueueEntry>,
    val currentIndex: Int,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    val speed: Float,
    val error: NavaError?,
    val autoplay: Boolean = true,
    val stopAtEnd: Boolean = false,
    val contextLabel: String? = null,
)

data class QueueSnapshot(
    val entries: List<QueueEntry>,
    val unshuffled: List<QueueEntry>,
    val currentIndex: Int,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    val contextLabel: String?,
    val context: QueueContext? = null,
    val autoplay: Boolean = true,
    val stopAtEnd: Boolean = false,
)

interface QueueManager {
    val snapshot: StateFlow<QueueSnapshot>
    fun play(request: PlayRequest)
    fun playNext(copyId: CopyId)
    fun addToQueue(copyId: CopyId)
    fun move(from: Int, to: Int)
    fun removeAt(index: Int)
    fun jump(index: Int)
    fun setShuffle(enabled: Boolean)
    fun cycleRepeat()
    fun setAutoplay(enabled: Boolean)
    fun setStopAtEnd(enabled: Boolean)
    fun clearUpcomingContext()
    fun upcomingCopyIds(): List<CopyId>
    fun onTrackEnded(): QueueEndDecision
    fun skipNext(): Int?
    fun skipPrevious(positionMs: Long): Int?
}

interface PlayerController {
    val state: StateFlow<PlayerState>
    fun play(request: PlayRequest)
    fun toggle()
    fun pause()
    fun seekTo(positionMs: Long)
    fun next()
    fun previous()
    fun jumpTo(index: Int)
    fun playNext(copyId: CopyId)
    fun addToQueue(copyId: CopyId)
    fun move(from: Int, to: Int)
    fun removeAt(index: Int)

    /**
     * Drops every queued copy of [copyId], one item at a time.
     * When [copyId] is not queued this returns false and does not replace the playlist.
     */
    fun dropQueued(copyId: CopyId): Boolean = false

    fun setShuffle(enabled: Boolean)
    fun cycleRepeat()
    fun setAutoplay(enabled: Boolean)
    fun setStopAtEnd(enabled: Boolean)
    fun clearUpcomingContext()
    fun stop()
    fun restorePaused(
        ids: List<CopyId>,
        index: Int,
        positionMs: Long,
        shuffle: Boolean = false,
        repeat: RepeatMode = RepeatMode.Off,
    )
}

enum class SkipDecision { Skip, Pause }

object SkipBudget {
    fun recordFailure(consecutive: Int, queueSize: Int): SkipDecision =
        if (consecutive < queueSize - 1) SkipDecision.Skip else SkipDecision.Pause
}

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
class DefaultQueueManager(
    private val random: Random = Random.Default,
    private val entryIds: () -> String = { Uuid.random().toString() },
) : QueueManager {
    private val _snapshot = MutableStateFlow(emptySnapshot())
    override val snapshot: StateFlow<QueueSnapshot> = _snapshot.asStateFlow()

    private var listenEntryId: String? = null
    private var listenCounted: Boolean = false

    override fun play(request: PlayRequest) {
        val created = request.copyIds.map { QueueEntry(entryIds(), it, QueueOrigin.Context) }
        val index = if (created.isEmpty()) -1 else request.startIndex.coerceIn(0, created.lastIndex)
        val ordered = if (request.shuffle && index >= 0) shuffleUpcoming(created, index, random) else created
        val current = _snapshot.value
        _snapshot.value = QueueSnapshot(
            entries = ordered,
            unshuffled = created,
            currentIndex = index,
            shuffle = request.shuffle,
            repeat = current.repeat,
            contextLabel = request.contextLabel,
            context = request.context,
            autoplay = current.autoplay,
            stopAtEnd = current.stopAtEnd,
        )
        resetListen()
    }

    override fun playNext(copyId: CopyId) {
        val snap = _snapshot.value
        if (snap.entries.isEmpty() || snap.currentIndex < 0) {
            play(PlayRequest(listOf(copyId), 0, snap.contextLabel, snap.shuffle))
            return
        }
        insert(copyId, snap.currentIndex + 1, snap.currentIndex + 1)
    }

    override fun addToQueue(copyId: CopyId) {
        val snap = _snapshot.value
        if (snap.entries.isEmpty() || snap.currentIndex < 0) {
            play(PlayRequest(listOf(copyId), 0, snap.contextLabel, false))
            return
        }
        val at = userZoneEnd(snap.entries, snap.currentIndex)
        val anchor = snap.entries.getOrNull(at)
        val unshuffledAt = if (anchor == null) {
            snap.unshuffled.size
        } else {
            snap.unshuffled.indexOfFirst { it.entryId == anchor.entryId }.let { index -> if (index < 0) snap.unshuffled.size else index }
        }
        insert(copyId, at, unshuffledAt)
    }

    override fun move(from: Int, to: Int) {
        val snap = _snapshot.value
        if (from !in snap.entries.indices || to !in snap.entries.indices || from == to) return
        val moving = snap.entries[from]
        val entries = snap.entries.toMutableList()
        entries.removeAt(from)
        entries.add(to, moving)
        val newIndex = when {
            from == snap.currentIndex -> to
            from < snap.currentIndex && to >= snap.currentIndex -> snap.currentIndex - 1
            from > snap.currentIndex && to <= snap.currentIndex -> snap.currentIndex + 1
            else -> snap.currentIndex
        }
        val unshuffled = snap.unshuffled.toMutableList()
        val removedAt = unshuffled.indexOfFirst { it.entryId == moving.entryId }
        if (removedAt >= 0) unshuffled.removeAt(removedAt)
        val predecessor = entries.getOrNull(entries.indexOfFirst { it.entryId == moving.entryId } - 1)
        val dest = if (predecessor == null) {
            0
        } else {
            unshuffled.indexOfFirst { it.entryId == predecessor.entryId }.let { index -> if (index < 0) unshuffled.size else index + 1 }
        }
        unshuffled.add(dest.coerceIn(0, unshuffled.size), moving)
        _snapshot.value = snap.copy(entries = entries, unshuffled = unshuffled, currentIndex = newIndex)
    }

    override fun removeAt(index: Int) {
        val snap = _snapshot.value
        if (index !in snap.entries.indices) return
        val removed = snap.entries[index]
        val remaining = snap.entries.filterIndexed { i, _ -> i != index }
        val newIndex = when {
            remaining.isEmpty() -> -1
            index == snap.currentIndex && index < snap.entries.lastIndex -> index
            index == snap.currentIndex -> remaining.lastIndex
            index < snap.currentIndex -> snap.currentIndex - 1
            else -> snap.currentIndex
        }
        _snapshot.value = snap.copy(
            entries = remaining,
            unshuffled = snap.unshuffled.filter { it.entryId != removed.entryId },
            currentIndex = newIndex,
        )
    }

    override fun jump(index: Int) {
        val snap = _snapshot.value
        if (index in snap.entries.indices) _snapshot.value = snap.copy(currentIndex = index)
    }

    override fun setShuffle(enabled: Boolean) {
        val snap = _snapshot.value
        if (snap.shuffle == enabled) return
        val entries = when {
            snap.entries.isEmpty() || snap.currentIndex < 0 -> snap.entries
            enabled -> shuffleUpcoming(snap.entries, snap.currentIndex, random)
            else -> restoreUpcomingOrder(snap)
        }
        _snapshot.value = snap.copy(entries = entries, shuffle = enabled)
    }

    override fun cycleRepeat() {
        val snap = _snapshot.value
        val next = when (snap.repeat) {
            RepeatMode.Off -> RepeatMode.All
            RepeatMode.All -> RepeatMode.One
            RepeatMode.One -> RepeatMode.Off
        }
        _snapshot.value = snap.copy(repeat = next)
    }

    override fun setAutoplay(enabled: Boolean) {
        val snap = _snapshot.value
        if (snap.autoplay == enabled) return
        _snapshot.value = snap.copy(autoplay = enabled)
    }

    override fun setStopAtEnd(enabled: Boolean) {
        val snap = _snapshot.value
        if (snap.stopAtEnd == enabled) return
        _snapshot.value = snap.copy(stopAtEnd = enabled)
    }

    override fun clearUpcomingContext() {
        val snap = _snapshot.value
        val current = snap.entries.getOrNull(snap.currentIndex)
        val entries = withoutUpcomingContext(snap.entries, snap.currentIndex)
        val kept = entries.map { it.entryId }.toSet()
        val index = if (current == null) -1 else entries.indexOfFirst { it.entryId == current.entryId }
        _snapshot.value = snap.copy(
            entries = entries,
            unshuffled = snap.unshuffled.filter { it.entryId in kept },
            currentIndex = index,
        )
    }

    override fun upcomingCopyIds(): List<CopyId> = upcomingPlaylistIds(_snapshot.value.entries, _snapshot.value.currentIndex)

    override fun onTrackEnded(): QueueEndDecision = applyEnd(skipping = false)

    override fun skipNext(): Int? {
        val decision = applyEnd(skipping = true)
        return when (decision.kind) {
            QueueEndKind.Advance, QueueEndKind.Wrap -> decision.index
            else -> null
        }
    }

    private fun applyEnd(skipping: Boolean): QueueEndDecision {
        val snap = _snapshot.value
        val decision = decideTrackEnd(
            currentIndex = snap.currentIndex,
            lastIndex = snap.entries.lastIndex,
            repeat = snap.repeat,
            autoplay = snap.autoplay,
            stopAtEnd = snap.stopAtEnd,
            skipping = skipping,
        )
        val index = when (decision.kind) {
            QueueEndKind.Advance, QueueEndKind.Wrap -> decision.index
            else -> snap.currentIndex
        }
        val stopAtEnd = if (decision.clearStopAtEnd) false else snap.stopAtEnd
        if (index != snap.currentIndex || stopAtEnd != snap.stopAtEnd) {
            _snapshot.value = snap.copy(currentIndex = index, stopAtEnd = stopAtEnd)
        }
        return decision
    }

    override fun skipPrevious(positionMs: Long): Int? {
        val snap = _snapshot.value
        if (snap.entries.isEmpty() || snap.currentIndex < 0) return null
        if (positionMs > PREVIOUS_RESTART_MS || snap.currentIndex == 0) return snap.currentIndex
        val index = snap.currentIndex - 1
        _snapshot.value = snap.copy(currentIndex = index)
        return index
    }

    fun stop() {
        val snap = _snapshot.value
        _snapshot.value = snap.copy(entries = emptyList(), unshuffled = emptyList(), currentIndex = -1)
        resetListen()
    }

    fun restore(snapshot: QueueSnapshot) {
        _snapshot.value = snapshot
        resetListen()
    }

    /** Restores a saved order. Shuffle is a flag only: the saved order is not shuffled again. */
    fun restorePausedQueue(ids: List<CopyId>, index: Int, shuffle: Boolean, repeat: RepeatMode) {
        play(PlayRequest(ids, index, null, false))
        val snap = _snapshot.value
        _snapshot.value = snap.copy(shuffle = shuffle, repeat = repeat)
    }

    fun openingPosition(positionMs: Long, durationMs: Long): Long {
        if (durationMs > 0 && durationMs - positionMs <= NEAR_END_MS) {
            onTrackEnded()
            return 0L
        }
        return positionMs
    }

    fun noteAudiblePosition(positionMs: Long, durationMs: Long): Boolean {
        val entry = _snapshot.value.entries.getOrNull(_snapshot.value.currentIndex) ?: return false
        if (listenEntryId != entry.entryId) {
            listenEntryId = entry.entryId
            listenCounted = false
        }
        val half = if (durationMs > 0) durationMs / 2 else Long.MAX_VALUE
        val threshold = minOf(LISTEN_MS, half)
        if (!listenCounted && positionMs >= threshold) {
            listenCounted = true
            return true
        }
        return false
    }

    private fun insert(copyId: CopyId, entriesAt: Int, unshuffledAt: Int) {
        val snap = _snapshot.value
        val entry = QueueEntry(entryIds(), copyId, QueueOrigin.UserQueue)
        val entries = snap.entries.toMutableList()
        entries.add(entriesAt.coerceIn(0, entries.size), entry)
        val unshuffled = snap.unshuffled.toMutableList()
        unshuffled.add(unshuffledAt.coerceIn(0, unshuffled.size), entry)
        _snapshot.value = snap.copy(entries = entries, unshuffled = unshuffled)
    }

    private fun resetListen() {
        listenEntryId = null
        listenCounted = false
    }

    private companion object {
        const val PREVIOUS_RESTART_MS = 3_000L
        const val NEAR_END_MS = 2_000L
        const val LISTEN_MS = 30_000L
    }
}

internal fun shuffleUpcoming(entries: List<QueueEntry>, currentIndex: Int, random: Random): List<QueueEntry> {
    if (currentIndex < 0 || currentIndex >= entries.lastIndex) return entries
    val prefix = entries.subList(0, currentIndex + 1)
    val rest = entries.subList(currentIndex + 1, entries.size)
    val user = rest.filter { it.origin == QueueOrigin.UserQueue }
    val context = rest.filter { it.origin == QueueOrigin.Context }.toMutableList()
    fisherYates(context, random)
    return prefix + user + context
}

internal fun <T> fisherYates(items: MutableList<T>, random: Random) {
    for (index in items.lastIndex downTo 1) {
        val swap = random.nextInt(index + 1)
        val tmp = items[index]
        items[index] = items[swap]
        items[swap] = tmp
    }
}

private fun restoreUpcomingOrder(snap: QueueSnapshot): List<QueueEntry> {
    if (snap.currentIndex < 0) return snap.unshuffled
    val current = snap.entries[snap.currentIndex]
    val history = snap.entries.take(snap.currentIndex)
    val upcomingIds = snap.entries.drop(snap.currentIndex + 1).map { it.entryId }.toSet()
    val upcoming = snap.unshuffled.filter { it.entryId in upcomingIds }
    return history + current + upcoming
}

private fun userZoneEnd(entries: List<QueueEntry>, currentIndex: Int): Int {
    var index = currentIndex + 1
    while (index < entries.size && entries[index].origin == QueueOrigin.UserQueue) index += 1
    return index
}

private fun emptySnapshot(): QueueSnapshot = QueueSnapshot(
    entries = emptyList(),
    unshuffled = emptyList(),
    currentIndex = -1,
    shuffle = false,
    repeat = RepeatMode.Off,
    contextLabel = null,
)
