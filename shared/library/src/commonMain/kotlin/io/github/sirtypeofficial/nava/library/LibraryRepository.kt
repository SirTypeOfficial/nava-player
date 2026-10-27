// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.AlbumEntity
import io.github.sirtypeofficial.nava.database.AlbumRow
import io.github.sirtypeofficial.nava.database.ArtistEntity
import io.github.sirtypeofficial.nava.database.ArtistRow
import io.github.sirtypeofficial.nava.database.DuplicateExceptionEntity
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.LibraryMetaEntity
import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.database.LocalAudioEntity
import io.github.sirtypeofficial.nava.database.StoredCopyRow
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.SyncReport
import io.github.sirtypeofficial.nava.model.AccountId
import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.ClusterId
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.Page
import io.github.sirtypeofficial.nava.model.PageCursor
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.TrackCopy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class LibraryQuery(
    val filter: SourceFilter = SourceFilter.All,
    val chatId: Long? = null,
    val folderPrefix: String? = null,
    val text: String? = null,
    val hideDuplicates: Boolean = false,
)

data class LibrarySummary(
    val copyCount: Int,
    val visibleCount: Int,
    val clusterCount: Int,
    val telegramCount: Int,
    val localCount: Int,
)

data class AlbumDetails(val album: Album, val tracks: List<LibraryRow>)

data class ArtistDetails(
    val artist: Artist,
    val albums: List<Album>,
    val tracks: List<LibraryRow>,
)

data class LocalCopyDraft(
    val volumeName: String,
    val mediaStoreId: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val bitrateBps: Int?,
    val codec: AudioCodec,
    val lossless: Boolean,
    val sizeBytes: Long,
    val displayPath: String,
    val mtimeEpochMs: Long,
    val relativeFolder: String,
)

interface LibraryRepository {
    fun observeSummary(): Flow<LibrarySummary>
    fun observeSongs(): Flow<List<LibraryRow>>
    fun observeAlbums(): Flow<List<Album>>
    fun observeArtists(): Flow<List<Artist>>
    suspend fun songs(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<LibraryRow>
    suspend fun albums(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Album>
    suspend fun artists(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Artist>
    suspend fun album(id: AlbumId): AlbumDetails?
    suspend fun artist(id: ArtistId): ArtistDetails?
    suspend fun copiesInCluster(id: ClusterId): List<TrackCopy>
    fun observeCopy(id: CopyId): Flow<TrackCopy?>
    suspend fun setImportedChats(accountId: AccountId, chatIds: Set<Long>)
    suspend fun syncAll(reason: SyncReason): SyncReport
    suspend fun setManualPreferred(clusterId: ClusterId, copyId: CopyId)
    suspend fun clearManualPreferred(clusterId: ClusterId)
    suspend fun markNotDuplicates(a: CopyId, b: CopyId)
    suspend fun replaceMediaStoreScan(drafts: List<LocalCopyDraft>, generation: String, nowEpochMs: Long): SyncReport
    suspend fun readMeta(key: String): String?
}

class LibraryRepositoryImpl(
    private val dao: LibraryDao,
) : LibraryRepository {
    override fun observeSummary(): Flow<LibrarySummary> = dao.observeSummaryRows().map { rows ->
        val row = rows.firstOrNull()
        val copyCount = row?.copyCount?.toInt() ?: 0
        LibrarySummary(
            copyCount = copyCount,
            visibleCount = copyCount,
            clusterCount = row?.clusterCount?.toInt() ?: 0,
            telegramCount = row?.telegramCount?.toInt() ?: 0,
            localCount = row?.localCount?.toInt() ?: 0,
        )
    }

    override fun observeSongs(): Flow<List<LibraryRow>> =
        dao.observeCopies().map { rows -> rows.map { it.toLibraryRow() } }

    override fun observeAlbums(): Flow<List<Album>> =
        dao.observeAlbumRows().map { rows -> rows.map { it.toAlbum() } }

    override fun observeArtists(): Flow<List<Artist>> =
        dao.observeArtistRows().map { rows -> rows.map { it.toArtist() } }

    override suspend fun songs(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<LibraryRow> {
        val filtered = dao.observeCopies().first().filter { it.matches(query) }.map { it.toLibraryRow() }
        return pageOf(filtered, cursor, limit)
    }

    override suspend fun albums(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Album> {
        val text = query.text?.let(TextFold::fold)
        val filtered = observeAlbums().first().filter { album ->
            text == null || TextFold.fold(album.title).contains(text) ||
                album.artistName?.let { TextFold.fold(it).contains(text) } == true
        }
        return pageOf(filtered, cursor, limit)
    }

    override suspend fun artists(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Artist> {
        val text = query.text?.let(TextFold::fold)
        val filtered = observeArtists().first().filter { artist ->
            text == null || TextFold.fold(artist.name).contains(text)
        }
        return pageOf(filtered, cursor, limit)
    }

    override suspend fun album(id: AlbumId): AlbumDetails? {
        val album = observeAlbums().first().find { it.id == id } ?: return null
        val ids = dao.copiesInAlbum(id.value).toSet()
        val tracks = observeSongs().first().filter { it.copy.id.value in ids }
        return AlbumDetails(album, tracks)
    }

    override suspend fun artist(id: ArtistId): ArtistDetails? {
        val artist = observeArtists().first().find { it.id == id } ?: return null
        val albumIds = dao.albumIdsForArtist(id.value).toSet()
        val albums = observeAlbums().first().filter { it.id.value in albumIds }
        val copyIds = dao.copiesForArtist(id.value).toSet()
        val tracks = observeSongs().first().filter { it.copy.id.value in copyIds }
        return ArtistDetails(artist, albums, tracks)
    }

    override suspend fun copiesInCluster(id: ClusterId): List<TrackCopy> =
        dao.tracksInCluster(id.value).map { it.toTrackCopy() }

    override fun observeCopy(id: CopyId): Flow<TrackCopy?> =
        dao.observeTrack(id.value).map { entity -> entity?.toTrackCopy() }

    override suspend fun setImportedChats(accountId: AccountId, chatIds: Set<Long>) {
        dao.clearImported(accountId.value)
        if (chatIds.isNotEmpty()) dao.markImported(accountId.value, chatIds.toList())
    }

    override suspend fun syncAll(reason: SyncReason): SyncReport = SyncReport(0, 0, 0)

    override suspend fun setManualPreferred(clusterId: ClusterId, copyId: CopyId) {
        val now = 0L
        dao.setClusterPreferred(clusterId.value, copyId.value, now)
        dao.setManualFlag(clusterId.value, copyId.value)
    }

    override suspend fun clearManualPreferred(clusterId: ClusterId) {
        dao.clearClusterPreferred(clusterId.value, 0L)
        dao.clearManualFlags(clusterId.value)
    }

    override suspend fun markNotDuplicates(a: CopyId, b: CopyId) {
        val (lo, hi) = orderedPair(a.value, b.value)
        dao.insertException(DuplicateExceptionEntity(lo, hi, createdAtMs = 0L))
    }

    override suspend fun replaceMediaStoreScan(
        drafts: List<LocalCopyDraft>,
        generation: String,
        nowEpochMs: Long,
    ): SyncReport {
        val existing = dao.mediaStoreIds().toSet()
        val incoming = drafts.map { it.copyId().value }.toSet()
        drafts.chunked(BATCH).forEach { batch ->
            batch.forEach { draft -> dao.upsertMediaStore(draft.toCopy(nowEpochMs), draft.toLocal(), draft.toArtist(), draft.toAlbum()) }
        }
        val removed = (existing - incoming).toList()
        removed.chunked(BATCH).forEach { ids -> if (ids.isNotEmpty()) dao.deleteCopies(ids) }
        dao.upsertMeta(LibraryMetaEntity(LibraryMetaKeys.MEDIASTORE_GENERATION, generation))
        dao.upsertMeta(LibraryMetaEntity(LibraryMetaKeys.LAST_LOCAL_SCAN_MS, nowEpochMs.toString()))
        return SyncReport(upserted = drafts.size, removed = removed.size, failed = 0)
    }

    override suspend fun readMeta(key: String): String? = dao.meta(key)

    private fun StoredCopyRow.matches(query: LibraryQuery): Boolean {
        val sourceOk = when (query.filter) {
            SourceFilter.All -> true
            SourceFilter.Telegram -> sourceKind == "telegram"
            SourceFilter.OnDevice -> sourceKind == "mediaStore" || sourceKind == "saf"
            SourceFilter.Downloaded -> sourceKind != "telegram" || downloaded != 0
        }
        if (!sourceOk) return false
        if (query.chatId != null && chatId != query.chatId) return false
        val folder = relativeFolder
        if (query.folderPrefix != null && (folder == null || !folder.startsWith(query.folderPrefix))) return false
        val text = query.text?.let(TextFold::fold)
        if (text != null) {
            val haystack = TextFold.fold("$title $artistDisplay ${albumDisplay.orEmpty()}")
            if (!haystack.contains(text)) return false
        }
        if (query.hideDuplicates && clusterId != null && !manualPreferred && memberCount > 1) return false
        return true
    }

    private companion object {
        const val BATCH = 200
    }
}

private fun <T> pageOf(items: List<T>, cursor: PageCursor?, limit: Int): Page<T> {
    val offset = cursor?.value?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val page = items.drop(offset).take(limit)
    val next = if (offset + page.size < items.size) PageCursor((offset + page.size).toString()) else null
    return Page(page, next)
}

private fun orderedPair(a: String, b: String): Pair<String, String> = if (a <= b) a to b else b to a

private fun LocalCopyDraft.copyId(): CopyId = CopyIds.mediaStore(volumeName, mediaStoreId)

private fun LocalCopyDraft.toCopy(nowEpochMs: Long): TrackCopyEntity = TrackCopyEntity(
    id = copyId().value,
    accountScope = AccountIds.device.value,
    title = title.ifBlank { displayPath.substringAfterLast('/') },
    artistDisplay = artist.orEmpty(),
    albumDisplay = album?.takeIf { it.isNotBlank() },
    durationMs = durationMs,
    bitrateBps = bitrateBps,
    codec = codec.name,
    lossless = lossless,
    sizeBytes = sizeBytes,
    fastHash = null,
    sourceKind = "mediaStore",
    clusterId = null,
    manualPreferred = false,
    hidden = false,
    addedAtMs = nowEpochMs,
    updatedAtMs = nowEpochMs,
)

private fun LocalCopyDraft.toLocal(): LocalAudioEntity = LocalAudioEntity(
    copyId = copyId().value,
    locatorKind = "mediaStore",
    mediaStoreId = mediaStoreId,
    volumeName = volumeName,
    documentUri = null,
    displayPath = displayPath,
    sizeBytes = sizeBytes,
    mtimeMs = mtimeEpochMs,
    relativeFolder = relativeFolder,
    safRootId = null,
)

private fun LocalCopyDraft.toArtist(): ArtistEntity? {
    val name = artist?.takeIf { it.isNotBlank() } ?: return null
    val key = TextFold.fold(name)
    if (key.isEmpty()) return null
    return ArtistEntity(id = "artist:$key", displayName = name, sortKey = key)
}

private fun LocalCopyDraft.toAlbum(): AlbumEntity? {
    val name = album?.takeIf { it.isNotBlank() } ?: return null
    val key = TextFold.fold(name)
    if (key.isEmpty()) return null
    val artistKey = artist?.let(TextFold::fold).orEmpty()
    return AlbumEntity(
        id = "album:$artistKey:$key",
        artistId = toArtist()?.id,
        displayName = name,
        sortKey = key,
        year = null,
    )
}

private fun StoredCopyRow.toLibraryRow(): LibraryRow = LibraryRow(
    copy = toTrackCopy(),
    locatorSummary = displayPath.orEmpty(),
    clusterSize = memberCount,
    isPreferred = manualPreferred || memberCount <= 1,
)

private fun StoredCopyRow.toTrackCopy(): TrackCopy = TrackCopy(
    id = CopyId(id),
    source = sourceKindFromStorage(sourceKind),
    accountScope = AccountId(accountScope),
    title = title,
    artists = artistDisplay.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty(),
    album = albumDisplay,
    durationMs = durationMs,
    bitrateBps = bitrateBps,
    codec = codecFromStorage(codec),
    lossless = lossless,
    sizeBytes = sizeBytes,
    artwork = null,
    clusterId = clusterId?.let(::ClusterId),
    addedAtEpochMs = addedAtMs,
)

private fun TrackCopyEntity.toTrackCopy(): TrackCopy = TrackCopy(
    id = CopyId(id),
    source = sourceKindFromStorage(sourceKind),
    accountScope = AccountId(accountScope),
    title = title,
    artists = artistDisplay.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty(),
    album = albumDisplay,
    durationMs = durationMs,
    bitrateBps = bitrateBps,
    codec = codecFromStorage(codec),
    lossless = lossless,
    sizeBytes = sizeBytes,
    artwork = null,
    clusterId = clusterId?.let(::ClusterId),
    addedAtEpochMs = addedAtMs,
)

private fun AlbumRow.toAlbum(): Album = Album(
    id = AlbumId(id),
    title = title,
    artistName = artistName,
    year = year,
    artwork = null,
    trackCount = trackCount.toInt(),
)

private fun ArtistRow.toArtist(): Artist = Artist(
    id = ArtistId(id),
    name = name,
    albumCount = albumCount.toInt(),
    trackCount = trackCount.toInt(),
)

private fun sourceKindFromStorage(value: String): SourceKind = when (value) {
    "telegram" -> SourceKind.Telegram
    "saf" -> SourceKind.Saf
    else -> SourceKind.MediaStore
}

private fun codecFromStorage(value: String): AudioCodec =
    AudioCodec.entries.find { it.name == value } ?: AudioCodec.Unknown
