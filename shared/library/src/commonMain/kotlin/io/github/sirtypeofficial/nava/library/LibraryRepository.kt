// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import androidx.paging.Pager
import androidx.paging.PagingData
import io.github.sirtypeofficial.nava.database.AlbumEntity
import io.github.sirtypeofficial.nava.database.AlbumRow
import io.github.sirtypeofficial.nava.database.ArtistEntity
import io.github.sirtypeofficial.nava.database.ClusterMemberUpdate
import io.github.sirtypeofficial.nava.database.CopyArtistEntity
import io.github.sirtypeofficial.nava.database.DedupSourceRow
import io.github.sirtypeofficial.nava.database.DuplicateClusterEntity
import io.github.sirtypeofficial.nava.database.DuplicateEdgeEntity
import io.github.sirtypeofficial.nava.database.DuplicateExceptionEntity
import io.github.sirtypeofficial.nava.database.ExternalKnownRow
import io.github.sirtypeofficial.nava.database.FastHashRow
import io.github.sirtypeofficial.nava.database.HiddenItemEntity
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.LibraryMetaEntity
import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.database.LocalAudioEntity
import io.github.sirtypeofficial.nava.database.MediaStoreUpsert
import io.github.sirtypeofficial.nava.database.StoredCopyRow
import io.github.sirtypeofficial.nava.database.TelegramAudioEntity
import io.github.sirtypeofficial.nava.database.TelegramChatEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.dedup.DedupCopy
import io.github.sirtypeofficial.nava.dedup.DedupInput
import io.github.sirtypeofficial.nava.dedup.rebuild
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
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.MetadataSanitizer
import io.github.sirtypeofficial.nava.model.mediaCreditOrNull
import io.github.sirtypeofficial.nava.model.Page
import io.github.sirtypeofficial.nava.model.PageCursor
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.local.EmbeddedTags
import io.github.sirtypeofficial.nava.local.OrganisedTrack
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.UNKNOWN_GROUP_KEY
import io.github.sirtypeofficial.nava.local.harmoniseArtistCasing
import io.github.sirtypeofficial.nava.local.organiseExternalTrack
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.TrackCopy
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryQuery(
    val filter: SourceFilter = SourceFilter.All,
    val chatId: Long? = null,
    val folderPrefix: String? = null,
    val text: String? = null,
    val hideDuplicates: Boolean = false,
    val telegramGroup: String? = null,
    val unknownCredits: Boolean = false,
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

data class LibrarySearch(
    val songs: List<LibraryRow>,
    val albums: List<Album>,
    val artists: List<Artist>,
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
    val mediaStoreAlbumId: Long? = null,
    val fastHash: String? = null,
    val reuseStoredHash: Boolean = true,
    val trackGainDb: Float? = null,
    val trackPeak: Float? = null,
    val albumGainDb: Float? = null,
    val albumPeak: Float? = null,
    val replayGainSeen: Boolean = false,
    val documentUri: String? = null,
    val sourceId: String? = null,
    val albumArtist: String? = null,
    val trackNumber: Int? = null,
    val year: Int? = null,
)

data class ExternalKnown(
    val documentUri: String,
    val copyId: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val fastHash: String?,
    val clusterId: String?,
    val manualPreferred: Boolean,
    val hidden: Boolean,
    val addedAtMs: Long,
    val trackGainDb: Float?,
    val trackPeak: Float?,
    val albumGainDb: Float?,
    val albumPeak: Float?,
    val replayGainSeen: Boolean,
)

data class MediaStoreCopy(
    val mediaStoreId: Long,
    val sizeBytes: Long?,
    val mtimeEpochMs: Long,
    val fastHash: String?,
    val copyId: String,
    val clusterId: String?,
    val manualPreferred: Boolean,
    val hidden: Boolean,
    val addedAtMs: Long,
    val trackGainDb: Float? = null,
    val trackPeak: Float? = null,
    val albumGainDb: Float? = null,
    val albumPeak: Float? = null,
    val replayGainSeen: Boolean = false,
    val displayPath: String = "",
    val durationMs: Long = 0,
)

data class MediaStoreHashUpdate(
    val volumeName: String,
    val mediaStoreId: Long,
    val fastHash: String?,
)

interface LibraryRepository {
    fun observeSummary(): Flow<LibrarySummary>
    fun observeFolders(): Flow<List<String>> = flowOf(emptyList())

    fun observeSongs(): Flow<List<LibraryRow>>
    fun observeAlbums(): Flow<List<Album>>
    fun observeArtists(): Flow<List<Artist>>
    suspend fun songs(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<LibraryRow>
    suspend fun albums(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Album>
    suspend fun artists(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Artist>
    fun pagedSongs(
        query: LibraryQuery,
        ordered: (List<LibraryRow>) -> List<LibraryRow> = { it },
    ): Flow<PagingData<LibraryRow>>
    fun pagedAlbums(query: LibraryQuery): Flow<PagingData<Album>>
    fun pagedArtists(query: LibraryQuery): Flow<PagingData<Artist>>
    suspend fun songIds(
        query: LibraryQuery,
        ordered: (List<LibraryRow>) -> List<LibraryRow> = { it },
    ): List<CopyId>
    /** Builds the folded search index so a later query does not scan on the tap. */
    suspend fun prepareSearch() {}

    suspend fun search(text: String, hideDuplicates: Boolean): LibrarySearch
    suspend fun album(id: AlbumId): AlbumDetails?
    suspend fun artist(id: ArtistId): ArtistDetails?
    suspend fun copiesInCluster(id: ClusterId): List<TrackCopy>
    fun observeCopy(id: CopyId): Flow<TrackCopy?>
    suspend fun setImportedChats(accountId: AccountId, chatIds: Set<Long>)
    suspend fun rememberTelegramChats(chats: List<TelegramChat>, selected: Set<Long>)
    suspend fun syncAll(reason: SyncReason): SyncReport
    suspend fun setManualPreferred(clusterId: ClusterId, copyId: CopyId)
    suspend fun clearManualPreferred(clusterId: ClusterId)
    suspend fun markNotDuplicates(a: CopyId, b: CopyId)
    suspend fun replaceMediaStoreScan(drafts: List<LocalCopyDraft>, generation: String, nowEpochMs: Long): SyncReport
    suspend fun loadMediaStoreCopies(): List<MediaStoreCopy>
    suspend fun writeMediaStoreMetadata(
        drafts: List<LocalCopyDraft>,
        known: List<MediaStoreCopy>,
        nowEpochMs: Long,
        prune: Boolean = true,
        onWritten: (Int) -> Unit = {},
    ): SyncReport

    suspend fun removeCopies(copyIds: List<String>)
    suspend fun updateMediaStoreHashes(updates: List<MediaStoreHashUpdate>, nowEpochMs: Long)
    suspend fun finishMediaStoreScan(generation: String, nowEpochMs: Long)
    suspend fun readMeta(key: String): String?
    suspend fun writeMeta(key: String, value: String)
    suspend fun upsertTelegramTracks(messages: List<TelegramAudio>, nowEpochMs: Long)
    suspend fun removeTelegramExcept(keepChatIds: Set<Long>)
    suspend fun removeAllTelegram()
    suspend fun rebuildDuplicatesNow(nowEpochMs: Long)
    suspend fun telegramFileIds(): Map<String, Int>
    suspend fun linkedLocalCopy(copyId: CopyId): String?
    suspend fun telegramLocalLinks(): Map<String, String>
    suspend fun externalKnown(sourceId: String): List<ExternalKnown>
    suspend fun replaceExternalScan(
        sourceId: String,
        presentDocumentUris: Set<String>,
        changed: List<LocalCopyDraft>,
        nowEpochMs: Long,
    ): SyncReport
    suspend fun retainExternalSources(prefix: String, keepSourceIds: Set<String>)
    fun observeHidden(): Flow<List<HiddenItem>>
    suspend fun hideFolder(path: String, label: String)
    /** @return the hidden-item key, or empty when nothing was stored. */
    suspend fun hideSong(copyId: String, mediaStoreId: Long?, label: String): String
    suspend fun unhide(kind: String, key: String)
    suspend fun unhideAll()
    suspend fun hiddenCopyIds(): Set<String>
    suspend fun indexedCopyIds(): Set<String>
    fun observeTelegramGroups(hideDuplicates: Flow<Boolean>): Flow<List<TelegramMusicGroup>>
}

class LibraryRepositoryImpl(
    private val dao: LibraryDao,
    private val sharingScope: CoroutineScope? = null,
    private val searchContext: CoroutineContext = EmptyCoroutineContext,
) : LibraryRepository {
    private val hiddenRefresh = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val searchCacheLock = Mutex()
    private var searchCache: Pair<String, LibrarySearchIndex>? = null

    /** How many times the folded index was built. Tests use this to prove a repeat query does not rebuild. */
    internal var searchIndexBuilds: Int = 0

    /** How many [LibraryRow]s the warm snapshot has built. A hide must not increase this for songs that stay. */
    internal val rowMaterializations: Int get() = rowCache.materializations
    private val visibleCache = IncrementalVisible()
    private val rowCache = IncrementalLibraryRows()

    /**
     * One warm snapshot. A hidden-row change keeps the same [StoredCopyRow] instances and reuses
     * [LibraryRow]s for songs that stay, so a hide does not rebuild the library on the main thread.
     */
    private val sharedLibrary: Flow<VisibleLibrary>? = sharingScope?.let { scope ->
        combine(dao.observeCopies(), dao.observeHidden()) { all, hidden ->
            val copies = visibleCache.apply(all, hidden)
            VisibleLibrary(copies, rowCache.apply(copies))
        }
            .distinctUntilChanged { previous, next -> previous.rows === next.rows }
            .flowOn(Dispatchers.Default)
            .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 300_000), replay = 1)
    }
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

    override fun observeFolders(): Flow<List<String>> =
        visibleCopies().map { rows ->
            rows.mapNotNull { row -> row.relativeFolder?.trim()?.takeIf { it.isNotEmpty() } }
                .distinct()
                .sortedBy { it.lowercase() }
        }

    override fun observeSongs(): Flow<List<LibraryRow>> =
        sharedLibrary?.map { it.rows } ?: coldLibrary().map { it.rows }

    override fun observeAlbums(): Flow<List<Album>> = combine(
        dao.observeAlbumRows(),
        dao.observeHidden(),
        visibleCopies(),
    ) { albums, hidden, copies ->
        if (hidden.isEmpty()) {
            albums.map { it.toAlbum() }
        } else {
            val counts = copies.mapNotNull { it.albumId }.groupingBy { it }.eachCount()
            albums.mapNotNull { row ->
                val count = counts[row.id] ?: return@mapNotNull null
                row.toAlbum().copy(trackCount = count)
            }
        }
    }

    override fun observeArtists(): Flow<List<Artist>> = combine(
        dao.observeArtistRows(),
        dao.observeHidden(),
    ) { rows, _ -> rows }.flatMapLatest { rows ->
        flow {
            val copies = visibleSnapshot()
            val visible = copies.map { it.id }.toSet()
            val albumOf = copies.associate { it.id to it.albumId }
            val links = dao.copyArtistLinks().filter { it.copyId in visible }
            emit(ArtistDirectory.assemble(rows, links, albumOf, dropUnlinked = true))
        }
    }

    override suspend fun songs(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<LibraryRow> {
        val library = currentLibrary()
        val matched = ArrayList<Int>(library.copies.size)
        for (index in library.copies.indices) {
            if (library.copies[index].matches(query)) matched.add(index)
        }
        if (query.telegramGroup != null) {
            val titles = dao.chatTitles().associate { it.chatId to it.title }
            val links = localChatIds(dao.observeCopies().first())
            val group = query.telegramGroup
            val kept = ArrayList<Int>(matched.size)
            for (index in matched) {
                if (library.copies[index].telegramGroupOf(links, titles)?.id == group) kept.add(index)
            }
            matched.clear()
            matched.addAll(kept)
        }
        val rows = if (library.rows.size == library.copies.size) {
            ArrayList<LibraryRow>(matched.size).also { chosen ->
                for (index in matched) chosen.add(library.rows[index])
            }
        } else {
            matched.map { library.copies[it].toLibraryRow() }
        }
        return pageOf(rows, cursor, limit)
    }

    override suspend fun albums(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Album> {
        val text = query.text?.let(TextFold::fold)
        var filtered = observeAlbums().first().filter { album ->
            text == null || TextFold.fold(album.title).contains(text) ||
                album.artistName?.let { TextFold.fold(it).contains(text) } == true
        }
        if (query.hideDuplicates) {
            val counts = preferredAlbumCounts()
            filtered = filtered.map { album -> album.copy(trackCount = counts[album.id.value] ?: 0) }
        }
        return pageOf(filtered, cursor, limit)
    }

    override suspend fun artists(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Artist> {
        val text = query.text?.let(TextFold::fold)
        var filtered = observeArtists().first().filter { artist ->
            text == null || TextFold.fold(artist.name).contains(text)
        }
        if (query.hideDuplicates) {
            val counts = preferredArtistCounts()
            filtered = filtered.map { artist ->
                val counted = counts[artist.id.value]
                artist.copy(
                    trackCount = counted?.first ?: 0,
                    albumCount = counted?.second ?: 0,
                )
            }
        }
        return pageOf(filtered, cursor, limit)
    }

    override fun pagedSongs(
        query: LibraryQuery,
        ordered: (List<LibraryRow>) -> List<LibraryRow>,
    ): Flow<PagingData<LibraryRow>> = pagingFlow(observeSongs()) {
        ordered(songs(query, null, Int.MAX_VALUE).items)
    }

    override fun pagedAlbums(query: LibraryQuery): Flow<PagingData<Album>> = pagingFlow(observeAlbums()) {
        albums(query, null, Int.MAX_VALUE).items
    }

    override fun pagedArtists(query: LibraryQuery): Flow<PagingData<Artist>> = pagingFlow(observeArtists()) {
        artists(query, null, Int.MAX_VALUE).items
    }

    override suspend fun songIds(
        query: LibraryQuery,
        ordered: (List<LibraryRow>) -> List<LibraryRow>,
    ): List<CopyId> = ordered(songs(query, null, Int.MAX_VALUE).items).map { it.copy.id }

    override suspend fun prepareSearch() {
        withContext(searchContext) { searchIndex() }
    }

    override suspend fun search(text: String, hideDuplicates: Boolean): LibrarySearch {
        val folded = DisplayMetadataNormalizer.searchKey(text)
        if (folded.isEmpty()) return LibrarySearch(emptyList(), emptyList(), emptyList())
        return withContext(searchContext) { searchIndex().query(folded, hideDuplicates) }
    }

    private suspend fun searchIndex(): LibrarySearchIndex = searchCacheLock.withLock {
        val generation = dao.searchGeneration()
        searchCache?.let { (stamp, index) ->
            if (stamp == generation) return@withLock index
        }
        val built = buildSearchIndex()
        val end = dao.searchGeneration()
        searchIndexBuilds += 1
        if (generation == end) searchCache = end to built
        built
    }

    private suspend fun buildSearchIndex(): LibrarySearchIndex {
        val hidden = dao.hiddenItems()
        val hiddenIndex = if (hidden.isEmpty()) null else HiddenKeyIndex(hidden)
        val songs = dao.observeCopies().first()
            .asSequence()
            .filter { hiddenIndex == null || !hiddenIndex.excludes(it) }
            .filter { it.localCopyId.isNullOrBlank() || it.sourceKind != "telegram" }
            .map { row ->
                val shown = DisplayMetadataNormalizer.present(row.title, row.artistDisplay, row.albumDisplay, row.displayPath)
                IndexedSong(
                    row = row.toLibraryRow(),
                    storedTitle = row.title,
                    storedId = row.id,
                    titleKey = TextFold.fold(shown.title),
                    artistKey = TextFold.fold(parsedArtistSearchText(shown.artist)),
                    albumKey = TextFold.fold(shown.album),
                    preferred = row.clusterId == null || row.id == row.preferredCopyId,
                )
            }
            .toList()
        val albums = if (hidden.isEmpty()) {
            dao.observeAlbumRows().first().map { it.toAlbum() }
        } else {
            observeAlbums().first()
        }.map { album ->
            IndexedAlbum(
                album = album,
                titleKey = TextFold.fold(album.title),
                artistKey = album.artistName?.let(TextFold::fold),
            )
        }
        val artists = observeArtists().first().map { artist ->
            IndexedArtist(artist = artist, nameKey = TextFold.fold(artist.name))
        }
        return LibrarySearchIndex(songs, albums, artists)
    }

    override suspend fun album(id: AlbumId): AlbumDetails? {
        val album = observeAlbums().first().find { it.id == id } ?: return null
        val ids = dao.copiesInAlbum(id.value).toSet()
        val tracks = observeSongs().first().filter { it.copy.id.value in ids }
        return AlbumDetails(album, tracks)
    }

    override suspend fun artist(id: ArtistId): ArtistDetails? {
        val rows = dao.observeArtistRows().first()
        val listed = observeArtists().first()
        val artist = listed.find { it.id == id }
            ?: listed.find { candidate ->
                ArtistDirectory.storedIdsFor(rows, candidate.id.value).contains(id.value)
            }
            ?: return null
        val storedIds = ArtistDirectory.storedIdsFor(rows, artist.id.value)
        val albumIds = storedIds.flatMap { dao.albumIdsForArtist(it) }.toSet()
        val albums = observeAlbums().first().filter { it.id.value in albumIds }
        val copyIds = storedIds.flatMap { dao.copiesForArtist(it) }.toSet()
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

    override suspend fun rememberTelegramChats(
        chats: List<TelegramChat>,
        selected: Set<Long>,
    ) {
        chats.forEach { chat ->
            dao.upsertTelegramChat(
                TelegramChatEntity(
                    accountId = AccountIds.device.value,
                    chatId = chat.id,
                    title = chat.title.trim(),
                    chatType = chat.kind.name.lowercase(),
                    imported = chat.id in selected,
                    priorityRank = null,
                    lastSyncedAtMs = null,
                ),
            )
        }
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
        val report = writeMediaStoreMetadata(drafts, loadMediaStoreCopies(), nowEpochMs, prune = true) {}
        finishMediaStoreScan(generation, nowEpochMs)
        return report
    }

    override suspend fun loadMediaStoreCopies(): List<MediaStoreCopy> =
        dao.mediaStoreSnapshots().mapNotNull { row ->
            val mediaStoreId = row.mediaStoreId ?: return@mapNotNull null
            MediaStoreCopy(
                mediaStoreId = mediaStoreId,
                sizeBytes = row.sizeBytes,
                mtimeEpochMs = row.mtimeMs ?: Long.MIN_VALUE,
                fastHash = row.fastHash,
                copyId = row.copyId,
                clusterId = row.clusterId,
                manualPreferred = row.manualPreferred,
                hidden = row.hidden,
                addedAtMs = row.addedAtMs,
                trackGainDb = row.trackGainDb,
                trackPeak = row.trackPeak,
                albumGainDb = row.albumGainDb,
                albumPeak = row.albumPeak,
                replayGainSeen = row.replayGainSeen,
                displayPath = row.displayPath,
                durationMs = row.durationMs,
            )
        }

    override suspend fun writeMediaStoreMetadata(
        drafts: List<LocalCopyDraft>,
        known: List<MediaStoreCopy>,
        nowEpochMs: Long,
        prune: Boolean,
        onWritten: (Int) -> Unit,
    ): SyncReport {
        val byId = known.associateBy { it.mediaStoreId }
        val incoming = drafts.map { it.copyId().value }.toSet()
        val removed = if (prune) known.map { it.copyId }.filter { it !in incoming } else emptyList()
        var written = 0
        drafts.chunked(METADATA_BATCH).forEach { batch ->
            dao.upsertMediaStoreBatch(
                batch.map { draft ->
                    MediaStoreUpsert(
                        copy = draft.toCopy(nowEpochMs, byId[draft.mediaStoreId]),
                        local = draft.toLocal(),
                        artist = draft.toArtist(),
                        album = draft.toAlbum(),
                    )
                },
            )
            written += batch.size
            onWritten(written)
        }
        if (drafts.isEmpty()) onWritten(0)
        if (prune) removed.chunked(METADATA_BATCH).forEach { ids -> if (ids.isNotEmpty()) dao.deleteCopies(ids) }
        return SyncReport(upserted = drafts.size, removed = removed.size, failed = 0)
    }

    override suspend fun removeCopies(copyIds: List<String>) {
        copyIds.chunked(METADATA_BATCH).forEach { ids -> dao.deleteCopies(ids) }
    }

    override suspend fun updateMediaStoreHashes(updates: List<MediaStoreHashUpdate>, nowEpochMs: Long) {
        updates.chunked(HASH_BATCH).forEach { batch ->
            dao.updateFastHashBatch(
                batch.map { update -> FastHashRow(update.copyId().value, update.fastHash) },
                nowEpochMs,
            )
        }
    }

    override suspend fun finishMediaStoreScan(generation: String, nowEpochMs: Long) {
        dao.upsertMeta(LibraryMetaEntity(LibraryMetaKeys.MEDIASTORE_GENERATION, generation))
        dao.upsertMeta(LibraryMetaEntity(LibraryMetaKeys.LAST_LOCAL_SCAN_MS, nowEpochMs.toString()))
        rebuildDuplicates(nowEpochMs)
    }

    override suspend fun readMeta(key: String): String? = dao.meta(key)

    override suspend fun writeMeta(key: String, value: String) {
        dao.upsertMeta(LibraryMetaEntity(key, value))
    }

    override suspend fun upsertTelegramTracks(messages: List<TelegramAudio>, nowEpochMs: Long) {
        messages.forEach { message ->
            val copyId = CopyIds.telegram(AccountIds.device, message.chatId, message.messageId)
            val existing = dao.track(copyId.value)
            val previous = dao.telegramAudio(copyId.value)
            val titleText = MetadataSanitizer.text(
                message.title.ifBlank { message.fileName.substringBeforeLast('.').ifBlank { message.fileName } },
            ).ifBlank { "Audio" }
            val artistText = MetadataSanitizer.text(mediaCreditOrNull(message.performer).orEmpty())
            val codec = codecOfMime(message.mimeType)
            val shown = DisplayMetadataNormalizer.present(titleText, artistText, null, message.fileName)
            val foldedArtist = TextFold.fold(shown.artist)
            val artist = shown.artist.takeIf { it.isNotBlank() && it != UNKNOWN_CREDIT_BUCKET && foldedArtist.isNotEmpty() }?.let { name ->
                ArtistEntity(id = "artist:$foldedArtist", displayName = name, sortKey = foldedArtist)
            }
            val linked = linkLocalCopy(message)
            dao.upsertTelegramTrack(
                copy = TrackCopyEntity(
                    id = copyId.value,
                    accountScope = AccountIds.device.value,
                    title = titleText,
                    artistDisplay = artistText,
                    albumDisplay = null,
                    durationMs = message.durationSec.coerceAtLeast(0) * 1_000L,
                    bitrateBps = null,
                    codec = codec.name,
                    lossless = codec == AudioCodec.Flac || codec == AudioCodec.Alac ||
                        codec == AudioCodec.Wav || codec == AudioCodec.Aiff,
                    sizeBytes = message.size.coerceAtLeast(0L),
                    fastHash = existing?.fastHash,
                    sourceKind = "telegram",
                    clusterId = existing?.clusterId,
                    manualPreferred = existing?.manualPreferred ?: false,
                    hidden = existing?.hidden ?: false,
                    addedAtMs = existing?.addedAtMs ?: nowEpochMs,
                    updatedAtMs = nowEpochMs,
                    titleFolded = TextFold.fold(shown.title),
                    artistFolded = foldedArtist,
                    albumFolded = "",
                    replayGainTrackDb = existing?.replayGainTrackDb,
                    replayGainTrackPeak = existing?.replayGainTrackPeak,
                    replayGainAlbumDb = existing?.replayGainAlbumDb,
                    replayGainAlbumPeak = existing?.replayGainAlbumPeak,
                    replayGainSeen = existing?.replayGainSeen ?: false,
                ),
                audio = TelegramAudioEntity(
                    copyId = copyId.value,
                    accountId = AccountIds.device.value,
                    chatId = message.chatId,
                    messageId = message.messageId,
                    remoteUniqueId = message.fileUniqueId,
                    remoteFileId = message.fileId.toString(),
                    mime = message.mimeType.ifBlank { null },
                    fileName = message.fileName.ifBlank { null },
                    caption = null,
                    messageEpochSec = 0L,
                    downloaded = previous?.downloaded ?: false,
                    localPath = message.localPath?.takeIf { it.isNotBlank() } ?: previous?.localPath,
                    localCopyId = linked,
                ),
                artist = artist,
                artistLink = artist?.let { CopyArtistEntity(copyId.value, it.id, 0) },
            )
        }
    }

    override suspend fun removeTelegramExcept(keepChatIds: Set<Long>) {
        val drop = dao.telegramFiles().filter { it.chatId !in keepChatIds }.map { it.copyId }
        drop.chunked(500).forEach { ids -> dao.deleteCopies(ids) }
    }

    override suspend fun removeAllTelegram() {
        dao.telegramFiles().map { it.copyId }.chunked(500).forEach { ids -> dao.deleteCopies(ids) }
    }

    override suspend fun rebuildDuplicatesNow(nowEpochMs: Long) = rebuildDuplicates(nowEpochMs)

    override suspend fun telegramFileIds(): Map<String, Int> =
        dao.telegramFiles().mapNotNull { row ->
            val fileId = row.remoteFileId.toIntOrNull() ?: return@mapNotNull null
            row.copyId to fileId
        }.toMap()

    override suspend fun linkedLocalCopy(copyId: CopyId): String? =
        dao.telegramAudio(copyId.value)?.localCopyId?.takeIf { it.isNotBlank() }

    override suspend fun telegramLocalLinks(): Map<String, String> {
        val own = dao.telegramOwnPaths().mapNotNull { row ->
            row.localPath.takeIf { it.isNotBlank() }?.let { row.copyId to it }
        }.toMap()
        val linked = dao.telegramLocalLinks().mapNotNull { row ->
            linkedPlaybackUri(row.localCopyId, row.documentUri, row.displayPath)?.let { row.telegramCopyId to it }
        }.toMap()
        val documents = dao.localDocumentUris().mapNotNull { row ->
            val uri = row.documentUri?.takeIf { it.startsWith("content:") } ?: return@mapNotNull null
            row.copyId to uri
        }
        return own + linked + documents
    }

    override suspend fun externalKnown(sourceId: String): List<ExternalKnown> =
        dao.externalKnown(sourceId).mapNotNull { it.toExternalKnown() }

    override suspend fun replaceExternalScan(
        sourceId: String,
        presentDocumentUris: Set<String>,
        changed: List<LocalCopyDraft>,
        nowEpochMs: Long,
    ): SyncReport {
        val known = externalKnown(sourceId).associateBy { it.documentUri }
        val organised = harmoniseArtistCasing(
            changed.map { draft ->
                organiseExternalTrack(
                    draft.displayPath.substringAfterLast('/'),
                    EmbeddedTags(
                        title = draft.title,
                        artist = draft.artist,
                        albumArtist = draft.albumArtist,
                        album = draft.album,
                        trackNumber = draft.trackNumber,
                        year = draft.year,
                        durationMs = draft.durationMs,
                    ),
                )
            },
        )
        val removed = known.filterKeys { it !in presentDocumentUris }.values.map { it.copyId }
        changed.zip(organised).chunked(METADATA_BATCH).forEach { batch ->
            dao.upsertMediaStoreBatch(
                batch.map { (draft, credits) ->
                    val existing = known[draft.documentUri]?.toMediaStoreCopy(draft.mediaStoreId)
                    val parsed = parsedExternalArtists(draft.albumArtist, draft.artist)
                    val entities = when {
                        parsed.isNotEmpty() -> parsed.map { it.toEntity() }
                        credits.unknown -> listOfNotNull(credits.primaryEntity())
                        else -> emptyList()
                    }
                    MediaStoreUpsert(
                        copy = draft.toCopy(nowEpochMs, existing, credits).withExternalArtistCredit(parsed, credits.unknown),
                        local = draft.toLocal(),
                        artist = entities.firstOrNull(),
                        album = credits.albumEntity()?.withArtist(entities.firstOrNull()?.id),
                        moreArtists = entities.drop(1),
                        trackNumber = credits.trackNumber,
                    )
                },
            )
        }
        removed.chunked(METADATA_BATCH).forEach { ids -> if (ids.isNotEmpty()) dao.deleteCopies(ids) }
        rebuildDuplicates(nowEpochMs)
        return SyncReport(upserted = changed.size, removed = removed.size, failed = 0, kept = presentDocumentUris.size)
    }

    override suspend fun retainExternalSources(prefix: String, keepSourceIds: Set<String>) {
        val drop = dao.externalSources(prefix).filter { it.sourceId !in keepSourceIds }.map { it.copyId }
        drop.chunked(METADATA_BATCH).forEach { ids -> if (ids.isNotEmpty()) dao.deleteCopies(ids) }
    }

    override fun observeHidden(): Flow<List<HiddenItem>> = flow {
        emit(loadHidden())
        hiddenRefresh.collect { emit(loadHidden()) }
    }

    private suspend fun loadHidden(): List<HiddenItem> = dao.hiddenItems().map { it.toItem() }

    private fun notifyHidden() {
        hiddenRefresh.tryEmit(Unit)
    }

    override suspend fun hideFolder(path: String, label: String) {
        val key = normalizeHiddenFolder(path)
        if (key.isEmpty()) return
        dao.insertHidden(
            HiddenItemEntity(
                kind = HIDDEN_KIND_FOLDER,
                key = key,
                label = label.ifBlank { key },
                createdAtMs = System.currentTimeMillis(),
            ),
        )
        notifyHidden()
    }

    override suspend fun hideSong(copyId: String, mediaStoreId: Long?, label: String): String {
        val telegram = dao.telegramAudio(copyId)
        val local = dao.localAudio(copyId)
        val key = songHiddenKey(
            mediaStoreId ?: local?.mediaStoreId,
            telegram?.remoteUniqueId,
            local?.documentUri,
            copyId,
        )
        dao.insertHidden(
            HiddenItemEntity(
                kind = HIDDEN_KIND_SONG,
                key = key,
                label = label.ifBlank { copyId },
                createdAtMs = System.currentTimeMillis(),
            ),
        )
        notifyHidden()
        return key
    }

    override suspend fun unhide(kind: String, key: String) {
        dao.deleteHidden(kind, key)
        notifyHidden()
    }

    override suspend fun unhideAll() {
        dao.deleteAllHidden()
        notifyHidden()
    }

    override suspend fun hiddenCopyIds(): Set<String> {
        val hidden = dao.hiddenItems()
        if (hidden.isEmpty()) return emptySet()
        val index = HiddenKeyIndex(hidden)
        return dao.observeCopies().first().filter { index.excludes(it) }.map { it.id }.toSet()
    }

    override suspend fun indexedCopyIds(): Set<String> = visibleSnapshot().map { it.id }.toSet()

    override fun observeTelegramGroups(hideDuplicates: Flow<Boolean>): Flow<List<TelegramMusicGroup>> = channelFlow {
        combine(visibleCopies(), hideDuplicates) { rows, hide -> rows to hide }.collect { (rows, hide) ->
            val shown = if (hide) {
                rows.filter { it.clusterId == null || it.id == it.preferredCopyId }
            } else {
                rows
            }
            val titles = dao.chatTitles().associate { it.chatId to it.title }
            send(telegramGroups(shown, dao.observeCopies().first(), titles))
        }
    }

    private suspend fun linkLocalCopy(message: TelegramAudio): String? {
        if (message.size <= 0L) return null
        val candidates = dao.localCopiesBySize(message.size).map { row ->
            LocalCandidate(
                id = row.id,
                displayName = row.displayPath.substringAfterLast('/').substringAfterLast('\\'),
                sizeBytes = row.sizeBytes,
                durationMs = row.durationMs,
                title = row.title,
                artist = row.artistDisplay,
                path = row.displayPath,
                telegramDownload = row.sourceKind == TelegramDownloadLocations.DOWNLOADED_SOURCE ||
                    TelegramDownloadLocations.classify(row.displayPath) != null,
            )
        }
        val match = TelegramLocalMatcher.match(message, candidates)
        return when (match.strength) {
            MatchStrength.Strong, MatchStrength.Probable -> match.candidateId
            else -> null
        }
    }

    private fun StoredCopyRow.matches(query: LibraryQuery): Boolean {
        val sourceOk = when (query.filter) {
            SourceFilter.All -> true
            SourceFilter.Telegram -> isTelegramSource(sourceKind, displayPath, relativeFolder)
            SourceFilter.OnDevice -> sourceKind == "mediaStore" || sourceKind == "saf" ||
                sourceKind == "telegram_downloaded"
            SourceFilter.Downloaded -> sourceKind != "telegram" || downloaded != 0
        }
        if (!sourceOk) return false
        if (query.chatId == null && sourceKind == "telegram" && !localCopyId.isNullOrBlank()) return false
        if (query.chatId != null && chatId != query.chatId) return false
        val folder = relativeFolder
        if (query.folderPrefix != null && (folder == null || !folder.startsWith(query.folderPrefix))) return false
        val text = query.text?.let(DisplayMetadataNormalizer::searchKey)
        if (!text.isNullOrEmpty()) {
            val shown = DisplayMetadataNormalizer.present(title, artistDisplay, albumDisplay, displayPath)
            val haystack = TextFold.fold("${shown.title} ${parsedArtistSearchText(shown.artist)} ${shown.album}")
            if (!haystack.contains(text)) return false
        }
        if (query.unknownCredits && artistDisplay != UNKNOWN_CREDIT_BUCKET && albumDisplay != UNKNOWN_CREDIT_BUCKET) {
            return false
        }
        if (query.hideDuplicates && clusterId != null && id != preferredCopyId) return false
        return true
    }

    private fun coldLibrary(): Flow<VisibleLibrary> {
        val visible = IncrementalVisible()
        val rows = IncrementalLibraryRows()
        return combine(dao.observeCopies(), dao.observeHidden()) { all, hidden ->
            val copies = visible.apply(all, hidden)
            VisibleLibrary(copies, rows.apply(copies))
        }
    }

    private fun visibleCopies(): Flow<List<StoredCopyRow>> =
        sharedLibrary?.map { it.copies } ?: coldLibrary().map { it.copies }

    private suspend fun currentLibrary(): VisibleLibrary = sharedLibrary?.first() ?: coldLibrary().first()

    private suspend fun visibleSnapshot(): List<StoredCopyRow> = currentLibrary().copies

    private suspend fun preferredRows(): List<StoredCopyRow> =
        visibleSnapshot().filter { row -> row.clusterId == null || row.id == row.preferredCopyId }

    private suspend fun preferredAlbumCounts(): Map<String, Int> =
        preferredRows().mapNotNull { row -> row.albumId }.groupingBy { it }.eachCount()

    private suspend fun preferredArtistCounts(): Map<String, Pair<Int, Int>> {
        val rows = preferredRows()
        val visible = rows.map { it.id }.toSet()
        val albumOf = rows.associate { it.id to it.albumId }
        val links = dao.copyArtistLinks().filter { it.copyId in visible }
        return ArtistDirectory.assemble(
            dao.observeArtistRows().first(),
            links,
            albumOf,
            dropUnlinked = true,
        ).associate { it.id.value to (it.trackCount to it.albumCount) }
    }

    private suspend fun rebuildDuplicates(nowEpochMs: Long) {
        val sources = dao.dedupSources()
        val forbidden = dao.duplicateExceptions().map { it.copyLo to it.copyHi }.toSet()
        val previous = sources.mapNotNull { row -> row.clusterId?.let { row.id to it } }.toMap()
        val pins = sources.mapNotNull { row ->
            row.clusterId?.takeIf { row.manualPreferred }?.let { cluster -> cluster to row.id }
        }.toMap()
        var sequence = 0
        val result = withContext(Dispatchers.Default) {
            rebuild(
                DedupInput(
                    copies = sources.map { it.toDedupCopy() },
                    forbiddenPairs = forbidden,
                    previousClusterByCopy = previous,
                    manualPreferred = pins,
                ),
            ) { "dup:$nowEpochMs:${sequence++}" }
        }
        dao.replaceDuplicateGraph(
            clusters = result.clusters.map { cluster ->
                DuplicateClusterEntity(
                    id = cluster.id,
                    level = cluster.level.name,
                    preferredCopyId = cluster.preferredId,
                    preferenceSource = if (cluster.manualPreferred) "manual" else "rules",
                    memberCount = cluster.memberIds.size,
                    updatedAtMs = nowEpochMs,
                )
            },
            edges = result.edges.map { edge ->
                DuplicateEdgeEntity(
                    copyLo = edge.lo,
                    copyHi = edge.hi,
                    level = edge.level.name,
                    updatedAtMs = nowEpochMs,
                )
            },
            members = result.clusters.flatMap { cluster ->
                cluster.memberIds.map { copyId ->
                    ClusterMemberUpdate(
                        copyId = copyId,
                        clusterId = cluster.id,
                        manualPreferred = cluster.manualPreferred && copyId == cluster.preferredId,
                    )
                }
            },
        )
    }

    private companion object {
        const val METADATA_BATCH = 500
        const val HASH_BATCH = 100
    }
}

private fun <T : Any> pagingFlow(invalidations: Flow<*>, load: suspend () -> List<T>): Flow<PagingData<T>> = channelFlow {
    var current: LibraryCursorPagingSource<T>? = null
    val updates = launch {
        invalidations.drop(1).collect { current?.invalidate() }
    }
    try {
        Pager(
            config = LibraryPaging.config,
            pagingSourceFactory = {
                var snapshot: List<T>? = null
                LibraryCursorPagingSource { cursor, limit ->
                    val rows = snapshot ?: load().also { snapshot = it }
                    pageOf(rows, cursor, limit)
                }.also { current = it }
            },
        ).flow.collect { send(it) }
    } finally {
        updates.cancel()
    }
}

internal fun <T> pageOf(items: List<T>, cursor: PageCursor?, limit: Int): Page<T> {
    val offset = cursor?.value?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val page = items.drop(offset).take(limit)
    val next = if (offset + page.size < items.size) PageCursor((offset + page.size).toString()) else null
    return Page(page, next)
}

private fun orderedPair(a: String, b: String): Pair<String, String> = if (a <= b) a to b else b to a

private fun LocalCopyDraft.copyId(): CopyId =
    if (!documentUri.isNullOrBlank()) CopyIds.saf(documentUri) else CopyIds.mediaStore(volumeName, mediaStoreId)

private fun MediaStoreHashUpdate.copyId(): CopyId = CopyIds.mediaStore(volumeName, mediaStoreId)

private fun LocalCopyDraft.toCopy(
    nowEpochMs: Long,
    existing: MediaStoreCopy?,
    organised: OrganisedTrack? = null,
): TrackCopyEntity {
    val titleText = MetadataSanitizer.text(organised?.title ?: title.ifBlank { displayPath.substringAfterLast('/') })
        .ifBlank { MetadataSanitizer.text(displayPath.substringAfterLast('/')) }
    val artistText = MetadataSanitizer.text(organised?.artistDisplay ?: mediaCreditOrNull(artist).orEmpty())
    val albumText = (organised?.album ?: mediaCreditOrNull(album))?.let { MetadataSanitizer.text(it) }?.ifEmpty { null }
    val hash = fastHash ?: if (reuseStoredHash) existing?.fastHash else null
    val shown = DisplayMetadataNormalizer.present(titleText, artistText, albumText, displayPath)
    return TrackCopyEntity(
        id = copyId().value,
        accountScope = AccountIds.device.value,
        title = titleText,
        artistDisplay = artistText,
        albumDisplay = albumText,
        durationMs = durationMs,
        bitrateBps = bitrateBps,
        codec = codec.name,
        lossless = lossless,
        sizeBytes = sizeBytes,
        fastHash = hash,
        sourceKind = if (!sourceId.isNullOrBlank()) {
            TelegramDownloadLocations.DOWNLOADED_SOURCE
        } else {
            TelegramDownloadLocations.sourceKindForPaths(displayPath, relativeFolder)
        },
        clusterId = existing?.clusterId,
        manualPreferred = existing?.manualPreferred ?: false,
        hidden = existing?.hidden ?: false,
        addedAtMs = existing?.addedAtMs ?: nowEpochMs,
        updatedAtMs = nowEpochMs,
        titleFolded = TextFold.fold(shown.title),
        artistFolded = TextFold.fold(shown.artist),
        albumFolded = TextFold.fold(shown.album),
        replayGainTrackDb = trackGainDb,
        replayGainTrackPeak = trackPeak,
        replayGainAlbumDb = albumGainDb,
        replayGainAlbumPeak = albumPeak,
        replayGainSeen = replayGainSeen,
    )
}

private fun LocalCopyDraft.toLocal(): LocalAudioEntity = LocalAudioEntity(
    copyId = copyId().value,
    locatorKind = if (documentUri.isNullOrBlank()) "mediaStore" else "external",
    mediaStoreId = if (documentUri.isNullOrBlank()) mediaStoreId else null,
    volumeName = volumeName,
    documentUri = documentUri,
    displayPath = displayPath,
    sizeBytes = sizeBytes,
    mtimeMs = mtimeEpochMs,
    relativeFolder = relativeFolder,
    safRootId = sourceId,
    mediaStoreAlbumId = mediaStoreAlbumId,
    sourceId = sourceId,
)

private fun LocalCopyDraft.toArtist(): ArtistEntity? {
    val name = DisplayMetadataNormalizer.present(null, artist, null, displayPath).artist
    if (name.isEmpty() || name == UNKNOWN_CREDIT_BUCKET) return null
    val key = TextFold.fold(name)
    if (key.isEmpty()) return null
    return ArtistEntity(id = "artist:$key", displayName = name, sortKey = key)
}

private fun LocalCopyDraft.toAlbum(): AlbumEntity? {
    val name = DisplayMetadataNormalizer.present(null, null, album, displayPath).album
    if (name.isEmpty() || name == UNKNOWN_CREDIT_BUCKET) return null
    val key = TextFold.fold(name)
    if (key.isEmpty()) return null
    val credited = toArtist()
    return AlbumEntity(
        id = "album:${credited?.sortKey.orEmpty()}:$key",
        artistId = credited?.id,
        displayName = name,
        sortKey = key,
        year = year,
    )
}

private fun ExternalKnown.toMediaStoreCopy(mediaStoreId: Long): MediaStoreCopy = MediaStoreCopy(
    mediaStoreId = mediaStoreId,
    sizeBytes = sizeBytes,
    mtimeEpochMs = lastModifiedMs,
    fastHash = fastHash,
    copyId = copyId,
    clusterId = clusterId,
    manualPreferred = manualPreferred,
    hidden = hidden,
    addedAtMs = addedAtMs,
    trackGainDb = trackGainDb,
    trackPeak = trackPeak,
    albumGainDb = albumGainDb,
    albumPeak = albumPeak,
    replayGainSeen = replayGainSeen,
)

private fun ExternalKnownRow.toExternalKnown(): ExternalKnown? {
    val uri = documentUri?.takeIf { it.isNotBlank() } ?: return null
    return ExternalKnown(
        documentUri = uri,
        copyId = copyId,
        sizeBytes = sizeBytes,
        lastModifiedMs = mtimeMs,
        fastHash = fastHash,
        clusterId = clusterId,
        manualPreferred = manualPreferred,
        hidden = hidden,
        addedAtMs = addedAtMs,
        trackGainDb = trackGainDb,
        trackPeak = trackPeak,
        albumGainDb = albumGainDb,
        albumPeak = albumPeak,
        replayGainSeen = replayGainSeen,
    )
}

private fun OrganisedTrack.primaryEntity(): ArtistEntity? {
    // Local copy: primaryArtist is a public property of another module, so the
    // compiler will not smart-cast it.
    val artist = primaryArtist
    if (artist == null) {
        if (!unknown) return null
        return ArtistEntity(
            id = "artist:$UNKNOWN_GROUP_KEY",
            displayName = UNKNOWN_CREDIT_BUCKET,
            sortKey = UNKNOWN_GROUP_KEY,
        )
    }
    return ArtistEntity(
        id = "artist:$artistGroupKey",
        displayName = artist,
        sortKey = artistGroupKey,
    )
}

private fun OrganisedTrack.featuredEntities(): List<ArtistEntity> = featuredArtists.mapNotNull { name ->
    val key = TextFold.fold(name).ifBlank { return@mapNotNull null }
    ArtistEntity(id = "artist:$key", displayName = name, sortKey = key)
}

private fun OrganisedTrack.albumEntity(): AlbumEntity? {
    val name = album ?: return null
    if (albumGroupKey.isBlank()) return null
    val artistId = if (primaryArtist == null) {
        if (unknown) "artist:$UNKNOWN_GROUP_KEY" else null
    } else {
        "artist:$artistGroupKey"
    }
    return AlbumEntity(
        id = "album:$artistGroupKey:$albumGroupKey",
        artistId = artistId,
        displayName = name,
        sortKey = albumGroupKey,
        year = year,
    )
}

private data class VisibleLibrary(
    val copies: List<StoredCopyRow>,
    val rows: List<LibraryRow>,
)

internal fun StoredCopyRow.toLibraryRow(): LibraryRow {
    val shown = DisplayMetadataNormalizer.present(title, artistDisplay, albumDisplay, displayPath)
    return LibraryRow(
        copy = toTrackCopy(),
        locatorSummary = displayPath.orEmpty(),
        clusterSize = memberCount,
        isPreferred = clusterId == null || id == preferredCopyId,
        mediaStoreAlbumId = mediaStoreAlbumId,
        mediaStoreId = mediaStoreId,
        folder = relativeFolder?.trim().orEmpty(),
        documentUri = documentUri,
        albumLibraryId = albumId,
        artistLibraryId = ArtistNameParser.primaryLibraryId(artistDisplay, shown.artist, artistId),
    )
}

private fun StoredCopyRow.toTrackCopy(): TrackCopy {
    val shown = DisplayMetadataNormalizer.present(title, artistDisplay, albumDisplay, displayPath)
    return TrackCopy(
    id = CopyId(id),
    source = sourceKindFromStorage(sourceKind),
    accountScope = AccountId(accountScope),
    title = shown.title,
    artists = displayedArtists(artistDisplay, shown.artist),
    album = displayedAlbum(albumDisplay, shown.album),
    durationMs = durationMs,
    bitrateBps = bitrateBps,
    codec = codecFromStorage(codec),
    lossless = lossless,
    sizeBytes = sizeBytes,
    artwork = null,
    clusterId = clusterId?.let(::ClusterId),
    addedAtEpochMs = addedAtMs,
    )
}

private fun TrackCopyEntity.toTrackCopy(): TrackCopy {
    val shown = DisplayMetadataNormalizer.present(title, artistDisplay, albumDisplay, null)
    return TrackCopy(
    id = CopyId(id),
    source = sourceKindFromStorage(sourceKind),
    accountScope = AccountId(accountScope),
    title = shown.title,
    artists = displayedArtists(artistDisplay, shown.artist),
    album = displayedAlbum(albumDisplay, shown.album),
    durationMs = durationMs,
    bitrateBps = bitrateBps,
    codec = codecFromStorage(codec),
    lossless = lossless,
    sizeBytes = sizeBytes,
    artwork = null,
    clusterId = clusterId?.let(::ClusterId),
    addedAtEpochMs = addedAtMs,
    )
}

private fun displayedArtists(stored: String, shown: String): List<String> =
    ArtistNameParser.creditList(stored, shown)

private fun displayedAlbum(stored: String?, shown: String): String? = when {
    stored == UNKNOWN_CREDIT_BUCKET -> UNKNOWN_CREDIT_BUCKET
    shown.isEmpty() || shown == UNKNOWN_CREDIT_BUCKET -> null
    else -> shown
}

private fun AlbumRow.toAlbum(): Album = Album(
    id = AlbumId(id),
    title = displayedCredit(title),
    artistName = ArtistNameParser.creditLine(artistName),
    year = year,
    artwork = null,
    trackCount = trackCount.toInt(),
    mediaStoreAlbumId = mediaStoreAlbumId,
)

private fun displayedCredit(raw: String): String {
    if (raw == UNKNOWN_CREDIT_BUCKET) return raw
    return DisplayMetadataNormalizer.clean(raw)
}

private fun parsedArtistSearchText(shownArtist: String): String =
    ArtistNameParser.parse(shownArtist).joinToString(" ") { it.name }

private fun parsedExternalArtists(albumArtist: String?, artist: String?): List<ParsedArtist> {
    val fromAlbum = ArtistNameParser.parse(albumArtist)
    val fromTag = ArtistNameParser.parse(artist)
    return (fromAlbum + fromTag).distinctBy { it.groupKey }
}

private fun ParsedArtist.toEntity(): ArtistEntity = ArtistEntity(
    id = libraryId,
    displayName = name,
    sortKey = groupKey,
)

private fun TrackCopyEntity.withExternalArtistCredit(parsed: List<ParsedArtist>, unknown: Boolean): TrackCopyEntity {
    if (unknown || parsed.isEmpty()) return this
    val credit = MetadataSanitizer.text(storedArtistCredit(parsed))
    if (credit.isBlank()) return this
    val shown = DisplayMetadataNormalizer.clean(credit)
    return copy(artistDisplay = credit, artistFolded = TextFold.fold(shown))
}

private fun storedArtistCredit(parsed: List<ParsedArtist>): String = when {
    parsed.size == 1 -> parsed[0].name
    else -> parsed[0].name + " feat. " + parsed.drop(1).joinToString(", ") { it.name }
}

private fun AlbumEntity.withArtist(artistId: String?): AlbumEntity =
    if (artistId == null) copy(artistId = null) else copy(artistId = artistId)

private fun codecOfMime(mime: String): AudioCodec = when (mime.lowercase()) {
    "audio/mpeg", "audio/mp3" -> AudioCodec.Mp3
    "audio/mp4", "audio/aac", "audio/aacp" -> AudioCodec.Aac
    "audio/flac" -> AudioCodec.Flac
    "audio/alac" -> AudioCodec.Alac
    "audio/opus" -> AudioCodec.Opus
    "audio/ogg", "audio/vorbis" -> AudioCodec.Vorbis
    "audio/wav", "audio/x-wav", "audio/wave" -> AudioCodec.Wav
    "audio/aiff", "audio/x-aiff" -> AudioCodec.Aiff
    else -> AudioCodec.Unknown
}

private fun sourceKindFromStorage(value: String): SourceKind = when (value) {
    "telegram" -> SourceKind.Telegram
    "telegram_downloaded" -> SourceKind.TelegramDownloaded
    "saf" -> SourceKind.Saf
    else -> SourceKind.MediaStore
}

internal fun linkedPlaybackUri(localCopyId: String, documentUri: String?, displayPath: String): String? {
    documentUri?.takeIf { it.isNotBlank() }?.let { return it }
    if (localCopyId.startsWith("ms:")) {
        val rest = localCopyId.removePrefix("ms:")
        val id = rest.substringAfterLast(':')
        if (id.toLongOrNull() != null) {
            val volume = rest.substringBeforeLast(':').ifBlank { "external" }
            return "content://media/$volume/audio/media/$id"
        }
    }
    return displayPath.takeIf { it.isNotBlank() }
}

private fun codecFromStorage(value: String): AudioCodec =
    AudioCodec.entries.find { it.name == value } ?: AudioCodec.Unknown

private fun DedupSourceRow.toDedupCopy(): DedupCopy {
    var tags = 0
    if (mediaStoreAlbumId != null && mediaStoreAlbumId != 0L) tags += 4
    if (mediaCreditOrNull(albumDisplay) != null) tags += 2
    if (mediaCreditOrNull(artistDisplay) != null) tags += 2
    return DedupCopy(
        id = id,
        remoteUniqueId = remoteUniqueId.orEmpty(),
        sizeBytes = sizeBytes,
        fastHash = fastHash,
        title = title,
        fileName = fileName,
        artists = mediaCreditOrNull(artistDisplay)?.let(::listOf).orEmpty(),
        durationMs = durationMs,
        downloadedOrLocal = downloaded != 0,
        lossless = lossless,
        bitrateBps = bitrateBps,
        tagScore = tags,
        priorityRank = if (sourceKind == "telegram") 0 else 1,
        telegramLocal = sourceKind == "telegram_downloaded",
        timeEpochMs = mtimeMs ?: addedAtMs,
        clusterId = clusterId,
        linkedCopyId = linkedCopyId,
        album = mediaCreditOrNull(albumDisplay),
    )
}
