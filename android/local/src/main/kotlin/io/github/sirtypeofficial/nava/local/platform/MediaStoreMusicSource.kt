// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.media.MediaMetadataRetriever
import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.dedup.fastHash
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.library.MediaStoreCopy
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.RowFate
import io.github.sirtypeofficial.nava.local.ScanReport
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.VOLUME_EXTERNAL
import io.github.sirtypeofficial.nava.local.dedupeVolumeRows
import io.github.sirtypeofficial.nava.local.encode
import io.github.sirtypeofficial.nava.local.fateOf
import io.github.sirtypeofficial.nava.local.isScannableAudio
import io.github.sirtypeofficial.nava.local.mediaStoreAudioSelection
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SourceAvailability
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.SyncReport
import io.github.sirtypeofficial.nava.local.SCAN_COMMIT_PAGE
import io.github.sirtypeofficial.nava.local.TAG_READ_PARALLELISM
import io.github.sirtypeofficial.nava.local.commitPages
import io.github.sirtypeofficial.nava.local.fingerprintUnchanged
import io.github.sirtypeofficial.nava.local.skipGenerationMatch
import io.github.sirtypeofficial.nava.local.tallyScan
import io.github.sirtypeofficial.nava.local.volumesToQuery
import io.github.sirtypeofficial.nava.local.audioGenerationKey
import io.github.sirtypeofficial.nava.local.shouldRebuildDuplicates
import androidx.annotation.RequiresApi
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.mediaCreditOrNull
import io.github.sirtypeofficial.nava.model.reportSanitized
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.ReplayGainTags
import io.github.sirtypeofficial.nava.settings.replayGainTagsFromBytes
import io.github.sirtypeofficial.nava.settings.scanAccepts
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.coroutineContext
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class MediaStoreMusicSource(
    private val context: Context,
    private val repository: LibraryRepository,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val scanFilter: suspend () -> LibraryScanFilter = { LibraryScanFilter() },
    debounceMs: Long = 2_000,
    private val now: () -> Long = System::currentTimeMillis,
    private val hashContent: (ContentResolver, Uri, Long) -> String? = ::contentFastHash,
    private val readGain: (ContentResolver, Uri) -> ReplayGainTags = ::readReplayGainHead,
    private val crashReporter: CrashReporter = NoopCrashReporter,
    private val generationOverride: (() -> String)? = null,
    private val readDuration: ((ContentResolver, Uri) -> Long)? = null,
    private val indexExternal: suspend (onProgress: (Int, Int) -> Unit) -> Unit = { _ -> },
    private val pageSize: Int = SCAN_COMMIT_PAGE,
    private val onPageCommitted: suspend (committed: Int) -> Unit = {},
    private val tagParallelism: Int = TAG_READ_PARALLELISM,
) : MusicSource {
    override val kind: SourceKind = SourceKind.MediaStore

    private val availabilityState = MutableStateFlow(SourceAvailability.Available)
    override val availability: StateFlow<SourceAvailability> = availabilityState.asStateFlow()

    private val progressState = MutableStateFlow<ScanProgress>(ScanProgress.Idle)
    override val scanProgress: StateFlow<ScanProgress> = progressState.asStateFlow()

    private val changeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override fun changes(): Flow<Unit> = changeEvents.asSharedFlow()

    private val gate = Mutex()
    private val followUp = AtomicReference<SyncReason?>(null)
    @Volatile private var lastReport = SyncReport(0, 0, 0)
    private var pendingFates: List<RowFate> = emptyList()

    private val debounce = ObserverDebounce(scope, debounceMs) { sync(SyncReason.Observer) }
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            debounce.notifyChanged()
        }
    }
    private var observing = false

    fun start() {
        if (observing) return
        observing = true
        scope.launch(io) {
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }
    }

    fun stop() {
        if (!observing) return
        observing = false
        debounce.cancel()
        scope.launch(io) {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    override suspend fun sync(reason: SyncReason): SyncReport = withContext(io) {
        coalesce(reason)
    }

    private suspend fun coalesce(reason: SyncReason): SyncReport {
        while (true) {
            if (!gate.tryLock()) {
                followUp.set(reason)
                gate.withLock { }
                if (followUp.get() == null) return lastReport
                continue
            }
            try {
                var next: SyncReason? = reason
                var report = lastReport
                var followedUp = false
                while (next != null) {
                    followUp.set(null)
                    report = runScan(next)
                    indexExternal { done, total ->
                        progressState.value = ScanProgress.Scanning(phase = 3, done = done, total = total)
                    }
                    changeEvents.tryEmit(Unit)
                    next = if (followedUp) null else followUp.getAndSet(null)
                    followedUp = true
                }
                followUp.set(null)
                lastReport = report
                return report
            } finally {
                if (followUp.get() == null) progressState.value = ScanProgress.Idle
                gate.unlock()
            }
        }
    }

    private suspend fun runScan(reason: SyncReason): SyncReport = try {
        scanBody(reason)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: SecurityException) {
        crashReporter.reportSanitized(ErrorArea.Scan, error)
        availabilityState.value = SourceAvailability.PermissionMissing
        SyncReport(0, 0, failed = 1)
    } catch (error: Exception) {
        crashReporter.reportSanitized(ErrorArea.Scan, error)
        availabilityState.value = SourceAvailability.Failed
        SyncReport(0, 0, failed = 1)
    }

    private suspend fun scanBody(reason: SyncReason): SyncReport {
        coroutineContext.ensureActive()
        val generation = generation()
        val known = knownOrSkip(reason, generation) ?: return SyncReport(0, 0, 0)
        progressState.value = ScanProgress.Scanning(phase = 1, done = 0, total = 0)
        val resolver = context.contentResolver
        val filter = scanFilter()
        val knownById = known.associateBy { it.mediaStoreId }
        var raw = emptyList<LocalCopyDraft>()
        val queryMs = measureTimeMillis {
            val hidden = known.filter { it.hidden }.map { it.mediaStoreId }.toSet()
            val classified = readTracks(resolver, filter, hidden)
            pendingFates = classified.map { it.fate }
            raw = classified.filter { it.fate == RowFate.Kept || it.fate == RowFate.Hidden }.map { it.draft }
        }
        Log.d(TAG, "query ${queryMs}ms count=${raw.size}")
        val planned = raw.map { draft ->
            planLocalDraft(draft, knownById[draft.mediaStoreId], retryFailedHash = reason == SyncReason.UserRefresh)
        }
        val toWrite = if (reason == SyncReason.UserRefresh) {
            planned
        } else {
            planned.filter { needsMetadataWrite(it, knownById[it.mediaStoreId]) }
        }
        var upserted = 0
        val metaMs = measureTimeMillis {
            commitPages(toWrite, pageSize) { page, done, total ->
                val pageReport = repository.writeMediaStoreMetadata(page, known, now(), prune = false)
                upserted += pageReport.upserted
                progressState.value = ScanProgress.Scanning(phase = 1, done = done, total = total)
                changeEvents.tryEmit(Unit)
                onPageCommitted(done)
            }
        }
        Log.d(TAG, "metadata ${metaMs}ms rows=${toWrite.size} skipped=${planned.size - toWrite.size}")
        val present = planned.map { it.mediaStoreId }.toSet()
        val removed = known.filter { it.mediaStoreId !in present }.map { it.copyId }
        if (removed.isNotEmpty()) repository.removeCopies(removed)
        val pass = enrich(planned, resolver, filter, known)
        crashReporter.breadcrumb(
            "scan: hashed=${pass.hashedOk} failedHashes=${pass.failedHashes} ms=${pass.hashMs}",
        )
        val rebuild = shouldRebuildDuplicates(
            forced = reason == SyncReason.UserRefresh,
            upserted = upserted,
            removed = removed.size,
            enriched = pass.updated.size,
            dropped = pass.dropped.size,
        )
        val dedupMs = measureTimeMillis {
            if (rebuild) {
                repository.finishMediaStoreScan(generation, now())
            } else {
                repository.writeMeta(LibraryMetaKeys.MEDIASTORE_GENERATION, generation)
                repository.writeMeta(LibraryMetaKeys.LAST_LOCAL_SCAN_MS, now().toString())
            }
        }
        Log.d(TAG, "dedup ${dedupMs}ms count=${pass.kept} rebuilt=$rebuild")
        val stageReport = stageReport(present, now(), pass.durationDrops)
        repository.writeMeta(LibraryMetaKeys.LAST_SCAN_REPORT, stageReport.encode())
        availabilityState.value = if (pass.kept == 0) SourceAvailability.Empty else SourceAvailability.Available
        changeEvents.tryEmit(Unit)
        return SyncReport(
            upserted = upserted,
            removed = removed.size + pass.dropped.size,
            failed = 0,
            kept = stageReport.kept,
        )
    }

    private suspend fun knownOrSkip(reason: SyncReason, generation: String): List<MediaStoreCopy>? {
        if (reason != SyncReason.ColdStart) return repository.loadMediaStoreCopies()
        val stored = repository.readMeta(LibraryMetaKeys.MEDIASTORE_GENERATION)
        if (stored != null && stored == generation) {
            val known = repository.loadMediaStoreCopies()
            val needsTags = known.any { !it.replayGainSeen && (it.sizeBytes ?: 0L) > 0L }
            if (skipGenerationMatch(known.size, needsTags)) {
                Log.d(TAG, "skip generation match copies=${known.size}")
                return null
            }
            return known
        }
        return repository.loadMediaStoreCopies()
    }

    private fun readTracks(
        resolver: ContentResolver,
        filter: LibraryScanFilter,
        hiddenIds: Set<Long>,
    ): List<ClassifiedRow> {
        val api = Build.VERSION.SDK_INT
        val reported = externalVolumeNames()
        val rows = volumesToQuery(api, reported).flatMap { volume ->
            readVolume(resolver, volume, filter, hiddenIds)
        }
        val specific = rows.filter { it.draft.volumeName != VOLUME_EXTERNAL }
        val chosen = if (specific.isNotEmpty()) specific else rows
        return dedupeVolumeRows(chosen) { row ->
            "${row.draft.volumeName}|${row.draft.mediaStoreId}"
        }
    }

    private fun readVolume(
        resolver: ContentResolver,
        volume: String,
        filter: LibraryScanFilter,
        hiddenIds: Set<Long>,
    ): List<ClassifiedRow> {
        val api = Build.VERSION.SDK_INT
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (api >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.IS_AUDIOBOOK)
                add(MediaStore.Audio.Media.VOLUME_NAME)
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.MediaColumns.IS_PENDING)
            }
            if (api >= Build.VERSION_CODES.R) add(MediaStore.MediaColumns.IS_TRASHED)
        }.toTypedArray()
        val selection = mediaStoreAudioSelection(
            pendingColumn = if (api >= Build.VERSION_CODES.Q) MediaStore.MediaColumns.IS_PENDING else null,
            trashedColumn = if (api >= Build.VERSION_CODES.R) MediaStore.MediaColumns.IS_TRASHED else null,
        )
        val uri = if (api >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(volume)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val cursor = try {
            resolver.query(uri, projection, selection, null, null)
        } catch (_: IllegalArgumentException) {
            resolver.query(uri, projection, null, null, null)
        } ?: return emptyList()
        return cursor.use { readCursor(it, filter, hiddenIds, volume) }
    }

    private fun readCursor(
        cursor: android.database.Cursor,
        filter: LibraryScanFilter,
        hiddenIds: Set<Long>,
        queriedVolume: String,
    ): List<ClassifiedRow> {
        val rows = mutableListOf<ClassifiedRow>()
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
        val musicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
        val bookCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_AUDIOBOOK)
        val volumeCol = cursor.getColumnIndex(MediaStore.Audio.Media.VOLUME_NAME)
        val relativeCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
        while (cursor.moveToNext()) {
            val isMusic = if (musicCol >= 0) cursor.getInt(musicCol) else 1
            val isAudiobook = if (bookCol >= 0 && !cursor.isNull(bookCol)) cursor.getInt(bookCol) else 0
            val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
            if (!isScannableAudio(isMusic, isAudiobook, mime)) continue
            val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
            val relativePath = if (relativeCol >= 0) cursor.getString(relativeCol).orEmpty() else ""
            val relativeFolder = relativePath.trim().trim('/').ifBlank { path.substringBeforeLast('/', "") }
            val storedDuration = if (durationCol >= 0 && !cursor.isNull(durationCol)) cursor.getLong(durationCol) else 0L
            val sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
            val volume = if (volumeCol >= 0) cursor.getString(volumeCol) else null
            val volumeName = volume?.ifBlank { null } ?: queriedVolume.ifBlank { VOLUME_EXTERNAL }
            val mediaStoreId = cursor.getLong(idCol)
            val duration = storedDuration
            val forced = TelegramDownloadLocations.isAlwaysIndexedTelegramPath(relativeFolder) ||
                TelegramDownloadLocations.isAlwaysIndexedTelegramPath(path)
            val folderOk = scanAccepts(folderDuration(duration, filter), relativeFolder, filter, forceInclude = forced)
            val fate = fateOf(
                durationMs = duration,
                minDurationMs = filter.minDuration.millis,
                folderAccepted = folderOk,
                hidden = mediaStoreId in hiddenIds,
                duplicate = false,
                readable = true,
            )
            val codec = codecFor(mime)
            rows += ClassifiedRow(
                draft = LocalCopyDraft(
                    volumeName = volumeName,
                    mediaStoreId = mediaStoreId,
                    title = cursor.getString(titleCol).orEmpty(),
                    artist = mediaCreditOrNull(cursor.getString(artistCol)),
                    album = mediaCreditOrNull(cursor.getString(albumCol)),
                    durationMs = duration,
                    bitrateBps = null,
                    codec = codec,
                    lossless = codec == AudioCodec.Flac || codec == AudioCodec.Alac || codec == AudioCodec.Wav || codec == AudioCodec.Aiff,
                    sizeBytes = sizeBytes,
                    displayPath = path.ifBlank { relativePath },
                    mtimeEpochMs = cursor.getLong(modifiedCol) * 1_000,
                    relativeFolder = relativeFolder,
                    mediaStoreAlbumId = if (albumIdCol >= 0 && !cursor.isNull(albumIdCol)) cursor.getLong(albumIdCol) else null,
                ),
                fate = fate,
            )
        }
        return rows
    }

    private suspend fun stageReport(insertedIds: Set<Long>, nowMs: Long, durationDrops: Int): ScanReport {
        val base = tallyScan(pendingFates, nowMs)
        val rows = repository.songs(
            LibraryQuery(filter = SourceFilter.OnDevice, hideDuplicates = false),
            null,
            Int.MAX_VALUE,
        ).items
        val duplicates = rows.count { row ->
            val id = row.mediaStoreId
            id != null && id in insertedIds && !row.isPreferred
        }
        return base.copy(
            droppedDuplicate = duplicates,
            droppedDuration = base.droppedDuration + durationDrops,
            kept = (base.kept - duplicates - durationDrops).coerceAtLeast(0),
        )
    }

    /**
     * Names from [MediaStore.getExternalVolumeNames] (API 29). The scan uses them
     * only on API 30+, matching [volumesToQuery]. A direct [Build.VERSION.SDK_INT]
     * check is required: lint does not treat a local copy of the level as a guard.
     */
    private fun externalVolumeNames(): Set<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptySet()
        return try {
            MediaStore.getExternalVolumeNames(context)
        } catch (_: RuntimeException) {
            emptySet()
        }
    }

    private fun generation(): String {
        generationOverride?.let { return it() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            audioGeneration()?.let { return it }
            try {
                return MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL).toString()
            } catch (_: RuntimeException) {
                // Older test doubles do not implement generation.
            }
        }
        return "legacy:${now()}"
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun audioGeneration(): String? = try {
        val uri = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.GENERATION_MODIFIED), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(MediaStore.MediaColumns.GENERATION_MODIFIED)
                if (index < 0) {
                    null
                } else {
                    var newest = 0L
                    while (cursor.moveToNext()) newest = maxOf(newest, cursor.getLong(index))
                    audioGenerationKey(cursor.count, newest)
                }
            }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private suspend fun enrich(
        planned: List<LocalCopyDraft>,
        resolver: ContentResolver,
        filter: LibraryScanFilter,
        known: List<MediaStoreCopy>,
    ): TagPass {
        val needs = planned.filter { draft -> !draft.replayGainSeen || !draft.reuseStoredHash }
        if (needs.isEmpty()) return TagPass(emptyList(), emptyList(), planned.size, 0, 0, 0)
        val started = System.nanoTime()
        val updated = mutableListOf<LocalCopyDraft>()
        val dropped = mutableListOf<String>()
        var durationDrops = 0
        var hashedOk = 0
        var failedHashes = 0
        val plannedById = planned.associateBy { it.mediaStoreId }
        var done = 0
        val pageSize = this.pageSize.coerceAtLeast(1)
        needs.chunked(pageSize).forEach { chunk ->
            val chunkOutcomes = coroutineScope {
                val gate = Semaphore(tagParallelism.coerceAtLeast(1))
                chunk.map { draft ->
                    async {
                        gate.withPermit {
                            ensureActive()
                            enrichOne(draft, resolver, filter)
                        }
                    }
                }.awaitAll()
            }
            val chunkUpdated = mutableListOf<LocalCopyDraft>()
            val chunkDropped = mutableListOf<String>()
            chunkOutcomes.forEach { outcome ->
                when (outcome) {
                    is TagOutcome.Keep -> {
                        if (outcome.draft != plannedById[outcome.draft.mediaStoreId]) chunkUpdated += outcome.draft
                        if (outcome.hashed) hashedOk += 1
                        if (outcome.hashFailed) failedHashes += 1
                    }
                    is TagOutcome.Drop -> {
                        chunkDropped += outcome.copyId
                        if (outcome.shortDuration) durationDrops += 1
                    }
                }
            }
            done += chunk.size
            if (chunkUpdated.isNotEmpty()) repository.writeMediaStoreMetadata(chunkUpdated, known, now(), prune = false)
            if (chunkDropped.isNotEmpty()) repository.removeCopies(chunkDropped)
            updated.addAll(chunkUpdated)
            dropped.addAll(chunkDropped)
            progressState.value = ScanProgress.Scanning(phase = 2, done = done, total = needs.size)
            changeEvents.tryEmit(Unit)
        }
        val hashMs = ((System.nanoTime() - started) / 1_000_000L).toInt()
        Log.d(TAG, "tags ${hashMs}ms files=${needs.size} hashFailed=$failedHashes")
        val kept = planned.size - dropped.size
        return TagPass(updated, dropped, kept, durationDrops, hashedOk, failedHashes, hashMs)
    }

    private fun enrichOne(
        draft: LocalCopyDraft,
        resolver: ContentResolver,
        filter: LibraryScanFilter,
    ): TagOutcome {
        var next = draft
        if (next.durationMs <= 0L) {
            val probed = try {
                val reader = readDuration ?: ::readStoredDuration
                reader(resolver, mediaStoreUri(next.volumeName, next.mediaStoreId))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (next.sizeBytes <= 0L) {
                    return TagOutcome.Drop(copyIdOf(next), shortDuration = false)
                }
                0L
            }
            if (probed > 0L && filter.minDuration.millis > 0L && probed < filter.minDuration.millis) {
                return TagOutcome.Drop(copyIdOf(next), shortDuration = true)
            }
            if (probed > 0L) next = next.copy(durationMs = probed)
        }
        var hashed = false
        var hashFailed = false
        if (next.sizeBytes <= 0L) {
            next = next.copy(replayGainSeen = true, reuseStoredHash = true)
        } else {
            if (!next.replayGainSeen) {
                val tags = try {
                    readGain(resolver, mediaStoreUri(next.volumeName, next.mediaStoreId))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    ReplayGainTags()
                }
                next = next.copy(
                    trackGainDb = tags.trackGainDb,
                    trackPeak = tags.trackPeak,
                    albumGainDb = tags.albumGainDb,
                    albumPeak = tags.albumPeak,
                    replayGainSeen = true,
                )
            }
            if (!next.reuseStoredHash) {
                val fastHash = hashOrNull(resolver, next, hashContent)
                hashed = fastHash != null
                hashFailed = fastHash == null
                next = next.copy(fastHash = fastHash, reuseStoredHash = fastHash != null)
            }
        }
        return TagOutcome.Keep(next, hashed, hashFailed)
    }
}

private data class TagPass(
    val updated: List<LocalCopyDraft>,
    val dropped: List<String>,
    val kept: Int,
    val durationDrops: Int,
    val hashedOk: Int,
    val failedHashes: Int,
    val hashMs: Int = 0,
)

private sealed interface TagOutcome {
    data class Keep(val draft: LocalCopyDraft, val hashed: Boolean, val hashFailed: Boolean) : TagOutcome
    data class Drop(val copyId: String, val shortDuration: Boolean) : TagOutcome
}

private fun copyIdOf(draft: LocalCopyDraft): String = CopyIds.mediaStore(draft.volumeName, draft.mediaStoreId).value

private data class ClassifiedRow(val draft: LocalCopyDraft, val fate: RowFate)

/** Duration passed to the folder check so a short file is not also counted as a folder drop. */
private fun folderDuration(durationMs: Long, filter: LibraryScanFilter): Long {
    val floor = filter.minDuration.millis
    if (floor <= 0L) return if (durationMs > 0L) durationMs else 1L
    return if (durationMs > 0L) maxOf(durationMs, floor) else floor
}

private const val TAG = "NavaScan"

/**
 * True when [planned] must be written. An unchanged, fully tagged file is skipped so a rescan
 * with no file changes does not rewrite the whole library.
 */
internal fun needsMetadataWrite(planned: LocalCopyDraft, previous: MediaStoreCopy?): Boolean {
    if (previous == null) return true
    if (!planned.replayGainSeen || !planned.reuseStoredHash) return true
    if (planned.durationMs != previous.durationMs) return true
    return !fingerprintUnchanged(
        previous.displayPath,
        previous.sizeBytes,
        previous.mtimeEpochMs,
        planned.displayPath,
        planned.sizeBytes,
        planned.mtimeEpochMs,
    )
}

internal fun planLocalDraft(
    draft: LocalCopyDraft,
    previous: MediaStoreCopy?,
    retryFailedHash: Boolean = false,
): LocalCopyDraft {
    val same = previous != null && fingerprintUnchanged(
        previous.displayPath,
        previous.sizeBytes,
        previous.mtimeEpochMs,
        draft.displayPath,
        draft.sizeBytes,
        draft.mtimeEpochMs,
    )
    if (!same || previous == null) {
        return draft.copy(
            fastHash = null,
            reuseStoredHash = false,
            trackGainDb = null,
            trackPeak = null,
            albumGainDb = null,
            albumPeak = null,
            replayGainSeen = false,
        )
    }
    if (!previous.replayGainSeen && draft.sizeBytes > 0L) {
        return draft.copy(
            fastHash = null,
            reuseStoredHash = false,
            trackGainDb = null,
            trackPeak = null,
            albumGainDb = null,
            albumPeak = null,
            replayGainSeen = false,
        )
    }
    val duration = if (draft.durationMs > 0L) draft.durationMs else previous.durationMs
    val retryHash = retryFailedHash && previous.fastHash == null && draft.sizeBytes > 0L
    return draft.copy(
        durationMs = duration,
        fastHash = previous.fastHash,
        reuseStoredHash = !retryHash,
        trackGainDb = previous.trackGainDb,
        trackPeak = previous.trackPeak,
        albumGainDb = previous.albumGainDb,
        albumPeak = previous.albumPeak,
        replayGainSeen = previous.replayGainSeen,
    )
}

private fun hashOrNull(resolver: ContentResolver, draft: LocalCopyDraft, hashContent: (ContentResolver, Uri, Long) -> String?): String? {
    if (draft.sizeBytes <= 0L) return null
    return try {
        hashContent(resolver, mediaStoreUri(draft.volumeName, draft.mediaStoreId), draft.sizeBytes)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IOException) {
        null
    }
}

private const val HASH_WINDOW = 65_536
private const val TAG_WINDOW = 262_144

internal fun readReplayGainHead(resolver: ContentResolver, uri: Uri): ReplayGainTags {
    val bytes = try {
        resolver.openInputStream(uri)?.use { readUpTo(it, TAG_WINDOW) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    } ?: return ReplayGainTags()
    return replayGainTagsFromBytes(bytes)
}

internal fun contentFastHash(resolver: ContentResolver, uri: Uri, sizeBytes: Long): String? {
    if (sizeBytes <= 0L) return null
    return try {
        resolver.openInputStream(uri)?.use { input ->
            if (sizeBytes < HASH_WINDOW * 2L) {
                val head = readUpTo(input, sizeBytes.toInt())
                if (head.size.toLong() != sizeBytes) throw IOException("short read")
                fastHash(sizeBytes, head, byteArrayOf())
            } else {
                val head = readUpTo(input, HASH_WINDOW)
                if (head.size != HASH_WINDOW) throw IOException("short head")
                skipFully(input, sizeBytes - HASH_WINDOW * 2L)
                val tail = readUpTo(input, HASH_WINDOW)
                if (tail.size != HASH_WINDOW) throw IOException("short tail")
                fastHash(sizeBytes, head, tail)
            }
        }
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

private fun readStoredDuration(resolver: ContentResolver, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        resolver.openFileDescriptor(uri, "r")?.use { fd ->
            retriever.setDataSource(fd.fileDescriptor)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } ?: 0L
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        0L
    } finally {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) retriever.close() else retriever.release()
        } catch (_: Exception) {
            // The retriever can fail to release on a broken descriptor.
        }
    }
}

private fun mediaStoreUri(volumeName: String, id: Long): Uri {
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(volumeName)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    return ContentUris.withAppendedId(collection, id)
}

private fun readUpTo(input: InputStream, count: Int): ByteArray {
    val buffer = ByteArray(count)
    var offset = 0
    while (offset < count) {
        val read = input.read(buffer, offset, count - offset)
        if (read < 0) break
        offset += read
    }
    return if (offset == count) buffer else buffer.copyOf(offset)
}

private fun skipFully(input: InputStream, bytes: Long) {
    var left = bytes
    while (left > 0L) {
        val skipped = input.skip(left)
        if (skipped > 0L) {
            left -= skipped
        } else if (input.read() == -1) {
            throw IOException("eof")
        } else {
            left -= 1
        }
    }
}

internal fun codecFor(mime: String?): AudioCodec = when (mime?.lowercase()) {
    "audio/mpeg", "audio/mp3" -> AudioCodec.Mp3
    "audio/mp4", "audio/aac", "audio/m4a" -> AudioCodec.Aac
    "audio/flac" -> AudioCodec.Flac
    "audio/wav", "audio/x-wav" -> AudioCodec.Wav
    "audio/ogg", "audio/vorbis" -> AudioCodec.Vorbis
    "audio/opus" -> AudioCodec.Opus
    "audio/alac" -> AudioCodec.Alac
    "audio/aiff", "audio/x-aiff" -> AudioCodec.Aiff
    else -> AudioCodec.Unknown
}
