// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui

import io.github.sirtypeofficial.nava.library.AlbumDetails
import io.github.sirtypeofficial.nava.library.ArtistDetails
import io.github.sirtypeofficial.nava.library.LibraryQuery
import androidx.paging.Pager
import androidx.paging.PagingData
import io.github.sirtypeofficial.nava.library.LibraryPaging
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.libraryListPagingSource
import io.github.sirtypeofficial.nava.library.LibrarySearch
import io.github.sirtypeofficial.nava.library.LibrarySummary
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.library.MediaStoreCopy
import io.github.sirtypeofficial.nava.library.MediaStoreHashUpdate
import io.github.sirtypeofficial.nava.local.ScanProgress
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
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.Page
import io.github.sirtypeofficial.nava.model.PageCursor
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.TrackCopy
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.designsystem.NavaCornerScale
import io.github.sirtypeofficial.nava.designsystem.NavaGlassIntensity
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.settings.FolderSort
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.EqualizerCatalog
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.LyricsSource
import io.github.sirtypeofficial.nava.settings.ReduceMotionMode
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SleepTimerPreference
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SearchPicks
import io.github.sirtypeofficial.nava.settings.normalized
import io.github.sirtypeofficial.nava.settings.rememberSearchQuery
import io.github.sirtypeofficial.nava.settings.removeSearchQuery
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.ui.access.DevicePermissions
import io.github.sirtypeofficial.nava.ui.access.LibraryScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal fun sampleRow(id: String, title: String, artist: String = "Artist", folder: String = ""): LibraryRow = LibraryRow(
    copy = TrackCopy(
        id = CopyId(id),
        source = SourceKind.MediaStore,
        accountScope = AccountIds.device,
        title = title,
        artists = listOf(artist),
        album = null,
        durationMs = 180_000,
        bitrateBps = null,
        codec = AudioCodec.Mp3,
        lossless = false,
        sizeBytes = 1,
        artwork = null,
        clusterId = null,
        addedAtEpochMs = 0,
    ),
    locatorSummary = "",
    clusterSize = 1,
    isPreferred = true,
    folder = folder,
)

internal class FakeSettings(initial: Boolean = true) : SettingsRepository {
    private val values = MutableStateFlow(initial)
    private val mode = MutableStateFlow(ThemeMode.Dark)
    private val amoledValues = MutableStateFlow(false)
    private val style = MutableStateFlow(NavaDesignStyle.ImmersiveAudio)
    private val accent = MutableStateFlow<Int?>(null)
    private val densityValues = MutableStateFlow(NavaDensity.Comfortable)
    private val intensity = MutableStateFlow(NavaAnimationIntensity.DEFAULT)
    private val artwork = MutableStateFlow(true)
    private val blur = MutableStateFlow(0.6f)
    private val motion = MutableStateFlow(ReduceMotionMode.FollowSystem)

    override val hideDuplicates: Flow<Boolean> = values
    override suspend fun setHideDuplicates(enabled: Boolean) {
        values.value = enabled
    }

    override val themeMode: Flow<ThemeMode> = mode
    override suspend fun setThemeMode(value: ThemeMode) {
        mode.value = value
    }

    override val amoled: Flow<Boolean> = amoledValues
    override suspend fun setAmoled(enabled: Boolean) {
        amoledValues.value = enabled
    }

    override val designStyle: Flow<NavaDesignStyle> = style
    override suspend fun setDesignStyle(value: NavaDesignStyle) {
        style.value = value
        glass.value = value.defaultGlass
    }

    override val accentOverride: Flow<Int?> = accent
    override suspend fun setAccentOverride(argb: Int?) {
        accent.value = argb
    }

    override val density: Flow<NavaDensity> = densityValues
    override suspend fun setDensity(value: NavaDensity) {
        densityValues.value = value
    }

    override val animationIntensity: Flow<Float> = intensity
    override suspend fun setAnimationIntensity(value: Float) {
        intensity.value = NavaAnimationIntensity.nearest(value)
    }

    override val artworkColors: Flow<Boolean> = artwork
    override suspend fun setArtworkColors(enabled: Boolean) {
        artwork.value = enabled
    }

    override val artworkBlur: Flow<Float> = blur
    override suspend fun setArtworkBlur(amount: Float) {
        blur.value = amount.coerceIn(0f, 1f)
    }

    override val reduceMotion: Flow<ReduceMotionMode> = motion
    override suspend fun setReduceMotion(mode: ReduceMotionMode) {
        motion.value = mode
    }

    private val corner = MutableStateFlow(NavaCornerScale.DEFAULT)
    override val cornerScale: Flow<Float> = corner
    override suspend fun setCornerScale(scale: Float) {
        corner.value = scale.coerceIn(NavaCornerScale.MIN, NavaCornerScale.MAX)
    }

    private val glass = MutableStateFlow(NavaGlassIntensity.DEFAULT)
    override val glassIntensity: Flow<Float> = glass
    override suspend fun setGlassIntensity(amount: Float) {
        glass.value = amount.coerceIn(NavaGlassIntensity.MIN, NavaGlassIntensity.MAX)
    }

    private val crashReports = MutableStateFlow(false)
    override val crashReportsEnabled: Flow<Boolean> = crashReports
    override suspend fun setCrashReportsEnabled(enabled: Boolean) {
        crashReports.value = enabled
    }

    private val nextUp = MutableStateFlow("same_context")
    override val nextUpRule: Flow<String> = nextUp
    override suspend fun setNextUpRule(value: String) {
        nextUp.value = value
    }

    private val autoplayValues = MutableStateFlow(true)
    override val autoplay: Flow<Boolean> = autoplayValues
    override suspend fun setAutoplay(enabled: Boolean) {
        autoplayValues.value = enabled
    }

    private val sort = MutableStateFlow(SongSort())
    override val songSort: Flow<SongSort> = sort
    override suspend fun setSongSort(value: SongSort) {
        sort.value = value
    }

    private val listSorts = MutableStateFlow<Map<String, SongSort>>(emptyMap())
    override fun listSort(key: String): Flow<SongSort?> =
        if (key == "songs") sort.map { it } else listSorts.map { stored -> stored[key] }

    override suspend fun setListSort(key: String, value: SongSort) {
        if (key == "songs") {
            setSongSort(value)
        } else {
            listSorts.value = listSorts.value + (key to value)
        }
    }

    private val folders = MutableStateFlow(FolderSort.NameAsc)
    override val folderSort: Flow<FolderSort> = folders
    override suspend fun setFolderSort(value: FolderSort) {
        folders.value = value
    }

    private val telegramChats = MutableStateFlow<Set<Long>>(emptySet())
    override val telegramChatIds: Flow<Set<Long>> = telegramChats
    override suspend fun setTelegramChatIds(ids: Set<Long>) {
        telegramChats.value = ids
    }

    private val telegramCursors = MutableStateFlow<Map<Long, Long>>(emptyMap())
    override val telegramSyncCursors: Flow<Map<Long, Long>> = telegramCursors
    override suspend fun setTelegramSyncCursor(chatId: Long, messageId: Long) {
        telegramCursors.value = telegramCursors.value + (chatId to messageId)
    }

    override suspend fun clearTelegramSyncCursor(chatId: Long) {
        telegramCursors.value = telegramCursors.value - chatId
    }

    override suspend fun clearTelegramLibraryState() {
        telegramChats.value = emptySet()
        telegramCursors.value = emptyMap()
    }

    private val telegramSession = MutableStateFlow(false)
    override val telegramHadSession: Flow<Boolean> = telegramSession
    override suspend fun setTelegramHadSession(had: Boolean) {
        telegramSession.value = had
    }

    private val telegramPrompt = MutableStateFlow(true)
    override val showTelegramSourcesPrompt: Flow<Boolean> = telegramPrompt
    override suspend fun setShowTelegramSourcesPrompt(show: Boolean) {
        telegramPrompt.value = show
    }

    private val audio = MutableStateFlow(AudioSettings())
    override val audioSettings: Flow<AudioSettings> = audio
    override suspend fun setAudioSettings(value: AudioSettings) {
        audio.value = value.normalized()
    }

    private val scan = MutableStateFlow(LibraryScanFilter())
    override val libraryScan: Flow<LibraryScanFilter> = scan
    override suspend fun setLibraryScan(value: LibraryScanFilter) {
        scan.value = value.normalized()
    }

    private val noisy = MutableStateFlow(true)
    override val pauseOnBecomingNoisy: Flow<Boolean> = noisy
    override suspend fun setPauseOnBecomingNoisy(enabled: Boolean) {
        noisy.value = enabled
    }

    private val catalog = MutableStateFlow(EqualizerCatalog())
    override val equalizerCatalog: Flow<EqualizerCatalog> = catalog
    override suspend fun setEqualizerCatalog(value: EqualizerCatalog) {
        catalog.value = value
    }

    private val searches = MutableStateFlow<List<String>>(emptyList())
    override val searchHistory: Flow<List<String>> = searches
    override suspend fun rememberSearch(query: String) {
        searches.value = rememberSearchQuery(searches.value, query)
    }

    override suspend fun removeSearch(query: String) {
        searches.value = removeSearchQuery(searches.value, query)
    }

    override suspend fun clearSearchHistory() {
        searches.value = emptyList()
    }

    override suspend fun migrateSearchHistory() = Unit

    private val picks = MutableStateFlow<List<String>>(emptyList())
    override val searchPicks: Flow<List<String>> = picks
    override suspend fun rememberSearchPick(copyId: String) {
        picks.value = SearchPicks.remember(picks.value, copyId)
    }

    override suspend fun removeSearchPick(copyId: String) {
        picks.value = SearchPicks.remove(picks.value, copyId)
    }

    override suspend fun clearSearchPicks() {
        picks.value = emptyList()
    }

    private val lyrics = MutableStateFlow(LyricsSource.OfflineOnly)
    override val lyricsSource: Flow<LyricsSource> = lyrics
    override suspend fun setLyricsSource(source: LyricsSource) {
        lyrics.value = source
    }

    private val swipe = MutableStateFlow(RowSwipeSettings())
    override val rowSwipe: Flow<RowSwipeSettings> = swipe
    override suspend fun setRowSwipe(value: RowSwipeSettings) {
        swipe.value = value
    }

    internal val savedSleep = MutableStateFlow(SleepTimerPreference())
    override val sleepTimer: Flow<SleepTimerPreference> = savedSleep
    override suspend fun setSleepTimer(value: SleepTimerPreference) {
        savedSleep.value = value.normalized()
    }
}

internal class FakePermissions(var granted: Boolean) : DevicePermissions {
    override fun audioGranted(): Boolean = granted
}

internal class FakeScanner : LibraryScanner {
    val reasons = mutableListOf<SyncReason>()
    var failure: Exception? = null
    var report = io.github.sirtypeofficial.nava.local.SyncReport(0, 0, 0)
    val progress = MutableStateFlow<ScanProgress>(ScanProgress.Idle)
    override val scanProgress: StateFlow<ScanProgress> = progress.asStateFlow()
    override suspend fun scan(reason: SyncReason): io.github.sirtypeofficial.nava.local.SyncReport {
        reasons += reason
        failure?.let { throw it }
        return report
    }
}

internal class FakePlayerController : PlayerController {
    private val stateFlow = MutableStateFlow(idlePlayer())
    override val state: StateFlow<PlayerState> = stateFlow.asStateFlow()
    val plays = mutableListOf<PlayRequest>()
    var previousCalls = 0
    var shuffle: Boolean? = null
    var jumped: Int? = null
    var moved: Pair<Int, Int>? = null

    fun emit(value: PlayerState) {
        stateFlow.value = value
    }

    override fun play(request: PlayRequest) {
        plays += request
    }

    override fun toggle() = Unit
    override fun pause() = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun next() = Unit

    override fun previous() {
        previousCalls += 1
    }

    override fun jumpTo(index: Int) {
        jumped = index
    }

    val playedNext = mutableListOf<CopyId>()
    val queued = mutableListOf<CopyId>()

    override fun playNext(copyId: CopyId) {
        playedNext += copyId
    }

    override fun addToQueue(copyId: CopyId) {
        queued += copyId
    }

    override fun move(from: Int, to: Int) {
        moved = from to to
    }

    override fun removeAt(index: Int) = Unit

    override fun setShuffle(enabled: Boolean) {
        shuffle = enabled
    }

    override fun cycleRepeat() = Unit

    override fun setAutoplay(enabled: Boolean) {
        stateFlow.value = stateFlow.value.copy(autoplay = enabled)
    }

    override fun setStopAtEnd(enabled: Boolean) {
        stateFlow.value = stateFlow.value.copy(stopAtEnd = enabled)
    }

    override fun clearUpcomingContext() = Unit

    override fun stop() = Unit
    override fun restorePaused(
        ids: List<CopyId>,
        index: Int,
        positionMs: Long,
        shuffle: Boolean,
        repeat: RepeatMode,
    ) = Unit
}

internal class FakeLibraryRepository(
    private val songsFlow: MutableStateFlow<List<LibraryRow>> = MutableStateFlow(emptyList()),
    private val albumsFlow: Flow<List<Album>> = flowOf(emptyList()),
    private val artistsFlow: Flow<List<Artist>> = flowOf(emptyList()),
) : LibraryRepository {
    override fun observeSummary(): Flow<LibrarySummary> = flowOf(LibrarySummary(0, 0, 0, 0, 0))
    override fun observeSongs(): Flow<List<LibraryRow>> = songsFlow
    override fun observeAlbums(): Flow<List<Album>> = albumsFlow
    override fun observeArtists(): Flow<List<Artist>> = artistsFlow
    override suspend fun songs(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<LibraryRow> {
        val visible = songsFlow.value.matching(query)
        val offset = cursor?.value?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val slice = visible.drop(offset).take(limit)
        val next = if (offset + slice.size < visible.size) PageCursor((offset + slice.size).toString()) else null
        return Page(slice, next)
    }
    override suspend fun albums(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Album> = Page(emptyList(), null)
    override suspend fun artists(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Artist> = Page(emptyList(), null)
    override fun pagedSongs(
        query: LibraryQuery,
        ordered: (List<LibraryRow>) -> List<LibraryRow>,
    ): Flow<PagingData<LibraryRow>> = songsFlow.flatMapLatest { rows ->
        val snapshot = ordered(rows.matching(query))
        Pager(config = LibraryPaging.config, pagingSourceFactory = { libraryListPagingSource(snapshot) }).flow
    }
    override fun pagedAlbums(query: LibraryQuery): Flow<PagingData<Album>> =
        flowOf(PagingData.from(emptyList<Album>()))
    override fun pagedArtists(query: LibraryQuery): Flow<PagingData<Artist>> =
        flowOf(PagingData.from(emptyList<Artist>()))
    override suspend fun songIds(
        query: LibraryQuery,
        ordered: (List<LibraryRow>) -> List<LibraryRow>,
    ): List<CopyId> = ordered(songs(query, null, Int.MAX_VALUE).items).map { it.copy.id }
    var searchResult: LibrarySearch = LibrarySearch(emptyList(), emptyList(), emptyList())
    val searches = mutableListOf<Pair<String, Boolean>>()
    override suspend fun search(text: String, hideDuplicates: Boolean): LibrarySearch {
        searches += text to hideDuplicates
        return searchResult
    }
    var albumDetails: AlbumDetails? = null
    override suspend fun album(id: AlbumId): AlbumDetails? = albumDetails
    override suspend fun artist(id: ArtistId): ArtistDetails? = null
    override suspend fun copiesInCluster(id: ClusterId): List<TrackCopy> = emptyList()
    override fun observeCopy(id: CopyId): Flow<TrackCopy?> = flowOf(null)
    override suspend fun setImportedChats(accountId: AccountId, chatIds: Set<Long>) = Unit
    override suspend fun rememberTelegramChats(
        chats: List<io.github.sirtypeofficial.nava.telegram.TelegramChat>,
        selected: Set<Long>,
    ) = Unit
    override suspend fun syncAll(reason: SyncReason): SyncReport = SyncReport(0, 0, 0)
    override suspend fun setManualPreferred(clusterId: ClusterId, copyId: CopyId) = Unit
    override suspend fun clearManualPreferred(clusterId: ClusterId) = Unit
    override suspend fun markNotDuplicates(a: CopyId, b: CopyId) = Unit
    override suspend fun replaceMediaStoreScan(
        drafts: List<LocalCopyDraft>,
        generation: String,
        nowEpochMs: Long,
    ): SyncReport = SyncReport(0, 0, 0)
    override suspend fun loadMediaStoreCopies(): List<MediaStoreCopy> = emptyList()
    override suspend fun writeMediaStoreMetadata(
        drafts: List<LocalCopyDraft>,
        known: List<MediaStoreCopy>,
        nowEpochMs: Long,
        prune: Boolean,
        onWritten: (Int) -> Unit,
    ): SyncReport = SyncReport(0, 0, 0)

    override suspend fun removeCopies(copyIds: List<String>) = Unit
    override suspend fun updateMediaStoreHashes(updates: List<MediaStoreHashUpdate>, nowEpochMs: Long) = Unit
    override suspend fun finishMediaStoreScan(generation: String, nowEpochMs: Long) = Unit
    val meta = mutableMapOf<String, String>()
    override suspend fun readMeta(key: String): String? = meta[key]
    override suspend fun writeMeta(key: String, value: String) {
        meta[key] = value
    }
    override suspend fun upsertTelegramTracks(messages: List<TelegramAudio>, nowEpochMs: Long) = Unit
    override suspend fun removeTelegramExcept(keepChatIds: Set<Long>) = Unit
    override suspend fun removeAllTelegram() = Unit
    override suspend fun rebuildDuplicatesNow(nowEpochMs: Long) = Unit
    override suspend fun telegramFileIds(): Map<String, Int> = emptyMap()
    override suspend fun linkedLocalCopy(copyId: CopyId): String? = null
    override suspend fun telegramLocalLinks(): Map<String, String> = emptyMap()
    override suspend fun externalKnown(sourceId: String): List<io.github.sirtypeofficial.nava.library.ExternalKnown> =
        emptyList()
    override suspend fun replaceExternalScan(
        sourceId: String,
        presentDocumentUris: Set<String>,
        changed: List<LocalCopyDraft>,
        nowEpochMs: Long,
    ): SyncReport = SyncReport(0, 0, 0)
    override suspend fun retainExternalSources(prefix: String, keepSourceIds: Set<String>) = Unit
    private val hidden = MutableStateFlow<List<io.github.sirtypeofficial.nava.library.HiddenItem>>(emptyList())
    override fun observeHidden(): Flow<List<io.github.sirtypeofficial.nava.library.HiddenItem>> = hidden
    override suspend fun hideFolder(path: String, label: String) {
        hidden.value = hidden.value + io.github.sirtypeofficial.nava.library.HiddenItem(0, "FOLDER", path, label, 0)
    }
    var beforeHideSong: (suspend () -> Unit)? = null

    override suspend fun hideSong(copyId: String, mediaStoreId: Long?, label: String): String {
        beforeHideSong?.invoke()
        val key = mediaStoreId?.let { "ms:$it" } ?: "copy:$copyId"
        hidden.value = hidden.value + io.github.sirtypeofficial.nava.library.HiddenItem(0, "SONG", key, label, 0)
        return key
    }

    fun hiddenSnapshot(): List<io.github.sirtypeofficial.nava.library.HiddenItem> = hidden.value
    override suspend fun unhide(kind: String, key: String) {
        hidden.value = hidden.value.filterNot { it.kind == kind && it.key == key }
    }
    override suspend fun unhideAll() {
        hidden.value = emptyList()
    }
    override suspend fun hiddenCopyIds(): Set<String> = emptySet()
    override suspend fun indexedCopyIds(): Set<String> = songsFlow.value.map { it.copy.id.value }.toSet()
    override fun observeTelegramGroups(hideDuplicates: Flow<Boolean>): Flow<List<io.github.sirtypeofficial.nava.library.TelegramMusicGroup>> =
        flowOf(emptyList())
}

private fun List<LibraryRow>.matching(query: LibraryQuery): List<LibraryRow> = filter { row ->
    val sourceOk = when (query.filter) {
        SourceFilter.All -> true
        SourceFilter.Telegram -> row.copy.source == SourceKind.Telegram ||
            row.copy.source == SourceKind.TelegramDownloaded ||
            row.folder.contains("Telegram", ignoreCase = true) ||
            row.locatorSummary.contains("Telegram", ignoreCase = true)
        SourceFilter.OnDevice -> row.copy.source == SourceKind.MediaStore || row.copy.source == SourceKind.Saf ||
            row.copy.source == SourceKind.TelegramDownloaded
        SourceFilter.Downloaded -> row.copy.source != SourceKind.Telegram
    }
    val prefix = query.folderPrefix
    val folderOk = prefix == null || row.folder.startsWith(prefix)
    sourceOk && folderOk && (!query.hideDuplicates || row.isPreferred)
}

internal class FakeFavoritesRepository : FavoritesRepository {
    val keys = MutableStateFlow<Set<String>>(emptySet())
    val toggles = mutableListOf<Pair<String, FavoriteSource>>()

    override suspend fun toggle(clusterKey: String, source: FavoriteSource) {
        toggles += clusterKey to source
        keys.value = if (clusterKey in keys.value) keys.value - clusterKey else keys.value + clusterKey
    }

    override fun observe(): Flow<Set<String>> = keys

    override suspend fun isFavorite(clusterKey: String): Boolean = clusterKey in keys.value

    override suspend fun readsAsFavorite(copyId: String): Boolean = false

    override suspend fun clearTelegram() = Unit
}

private fun idlePlayer(): PlayerState = PlayerState(
    queue = emptyList(),
    currentIndex = -1,
    isPlaying = false,
    positionMs = 0,
    durationMs = 0,
    shuffle = false,
    repeat = RepeatMode.Off,
    speed = 1f,
    error = null,
)
