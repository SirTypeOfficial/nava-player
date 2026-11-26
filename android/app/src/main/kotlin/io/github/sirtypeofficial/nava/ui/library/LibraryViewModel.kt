// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.cachedIn
import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.library.LibraryPaging
import io.github.sirtypeofficial.nava.library.sortingCollator
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.libraryListPagingSource
import io.github.sirtypeofficial.nava.local.RescanLibrary
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.reportSanitized
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.FolderSort
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.readPlaybackLibrary
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.access.DevicePermissions
import io.github.sirtypeofficial.nava.ui.access.LibraryScanner
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.SmartPlaylistSource
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AccessState { NeedsPermission, Ready }

data class LibraryUiState(
    val access: AccessState = AccessState.NeedsPermission,
    val loading: Boolean = true,
    val scanning: Boolean = false,
    val scanDone: Int = 0,
    val scanTotal: Int = 0,
    val songSort: SongSort = SongSort(),
    val folderSort: FolderSort = FolderSort.NameAsc,
    val scanFailed: Boolean = false,
    val telegramOnly: Boolean = false,
    val unknownOnly: Boolean = false,
    val home: LibraryHomeCounts = LibraryHomeCounts(),
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val permissions: DevicePermissions,
    private val scanner: LibraryScanner,
    private val settings: SettingsRepository,
    private val crashReporter: CrashReporter = NoopCrashReporter,
    private val folderContext: CoroutineContext = EmptyCoroutineContext,
    private val favoriteKeys: Flow<Set<String>> = flowOf(emptySet()),
    private val playlistCounts: Flow<Int> = flowOf(0),
    private val clusterStats: Flow<Map<String, ClusterPlayStat>> = flowOf(emptyMap()),
    private val smartLists: SmartPlaylistSource = EmptySmartPlaylistSource,
) : ViewModel() {
    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()
    private val found = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val foundSongs: Flow<Int> = found
    private var scanJob: Job? = null
    private val rescanLibrary = RescanLibrary { scanner.scan(it) }
    private var songSort = SongSort()
    private var playFacts: Map<String, ClusterPlayStat> = emptyMap()
    private var hideDuplicates = true
    private val telegramOnly = MutableStateFlow(false)
    private val unknownOnly = MutableStateFlow(false)
    private var unknownCredits = false

    val songs: Flow<PagingData<LibraryRow>> = combine(
        settings.hideDuplicates,
        settings.songSort,
        telegramOnly,
        unknownOnly,
        clusterStats,
    ) { hide, sort, telegram, unknown, stats ->
        hideDuplicates = hide
        songSort = sort
        unknownCredits = unknown
        playFacts = stats
        LibraryQuery(
            hideDuplicates = hide,
            filter = if (telegram) SourceFilter.Telegram else SourceFilter.All,
            unknownCredits = unknown,
        )
    }.flatMapLatest { query ->
        repository.pagedSongs(
            query,
            ordered = { rows -> sortedSongs(rows, songSort, stats = playFacts) },
        )
    }.cachedIn(viewModelScope)

    val albums: Flow<PagingData<Album>> = combine(
        settings.hideDuplicates,
        settings.listSort(ListSortKeys.ALBUMS),
    ) { hide, sort -> hide to sort }.flatMapLatest { (hide, sort) ->
        val query = LibraryQuery(hideDuplicates = hide)
        if (sort == null) {
            repository.pagedAlbums(query)
        } else {
            repository.observeAlbums().flatMapLatest {
                flow {
                    emit(sortAlbums(repository.albums(query, null, Int.MAX_VALUE).items, sort.toListSort(), sortingCollator()))
                }
            }.flatMapLatest { rows ->
                Pager(config = LibraryPaging.config, pagingSourceFactory = { libraryListPagingSource(rows) }).flow
            }
        }
    }.cachedIn(viewModelScope)

    val artists: Flow<PagingData<Artist>> = combine(
        settings.hideDuplicates,
        settings.listSort(ListSortKeys.ARTISTS),
    ) { hide, sort -> hide to sort }.flatMapLatest { (hide, sort) ->
        val query = LibraryQuery(hideDuplicates = hide)
        if (sort == null) {
            repository.pagedArtists(query)
        } else {
            repository.observeArtists().flatMapLatest {
                flow {
                    emit(sortArtists(repository.artists(query, null, Int.MAX_VALUE).items, sort.toListSort(), sortingCollator()))
                }
            }.flatMapLatest { rows ->
                Pager(config = LibraryPaging.config, pagingSourceFactory = { libraryListPagingSource(rows) }).flow
            }
        }
    }.cachedIn(viewModelScope)

    val folders: Flow<PagingData<LibraryFolder>> = combine(
        repository.observeSongs(),
        settings.libraryScan,
        settings.folderSort,
        settings.hideDuplicates,
        settings.listSort(ListSortKeys.FOLDERS),
    ) { rows, filter, sort, hide, listSort ->
        val visible = if (hide) rows.filter { it.isPreferred } else rows
        val aggregated = aggregateFolders(visible, filter)
        if (listSort == null) {
            sortFolders(aggregated, sort, folderCollator())
        } else {
            sortLibraryFolders(aggregated, listSort.toListSort(), sortingCollator())
        }
    }.flowOn(folderContext).flatMapLatest { rows ->
        Pager(
            config = LibraryPaging.config,
            pagingSourceFactory = { libraryListPagingSource(rows) },
        ).flow
    }.cachedIn(viewModelScope)

    init {
        if (permissions.audioGranted()) {
            _state.update { it.copy(access = AccessState.Ready) }
            refresh(SyncReason.ColdStart)
        } else {
            _state.update { it.copy(access = AccessState.NeedsPermission, loading = false, scanFailed = false) }
        }
        viewModelScope.launch {
            scanner.scanProgress.collect { progress ->
                _state.update { current ->
                    when (progress) {
                        ScanProgress.Idle -> current.copy(scanning = false, scanDone = 0, scanTotal = 0)
                        is ScanProgress.Scanning -> current.copy(
                            scanning = true,
                            scanDone = if (progress.phase == 1) progress.done else current.scanDone,
                            scanTotal = if (progress.phase == 1) progress.total else current.scanTotal,
                            loading = false,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            settings.songSort.collect { sort ->
                songSort = sort
                _state.update { it.copy(songSort = sort) }
            }
        }
        viewModelScope.launch {
            settings.folderSort.collect { sort ->
                _state.update { it.copy(folderSort = sort) }
            }
        }
        viewModelScope.launch {
            settings.hideDuplicates.collect { hideDuplicates = it }
        }
        viewModelScope.launch {
            val library = combine(
                repository.observeSongs(),
                repository.observeAlbums(),
                repository.observeArtists(),
                settings.hideDuplicates,
                settings.libraryScan,
            ) { songs, albums, artists, hide, scan ->
                HomeLibrarySlice(songs, albums.size, artists.size, hide, scan)
            }
            combine(library, favoriteKeys, playlistCounts, clusterStats, settings.searchPicks) { slice, _, playlists, _, _ ->
                HomeCountInput(slice, playlists)
            }.flatMapLatest { input ->
                flow {
                    val base = libraryHomeCounts(
                        songs = input.slice.songs,
                        albumCount = input.slice.albumCount,
                        artistCount = input.slice.artistCount,
                        hideDuplicates = input.slice.hideDuplicates,
                        scan = input.slice.scan,
                        playlistCount = input.playlistCount,
                    )
                    val aligned = try {
                        alignedSmartCounts(smartLists)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        crashReporter.reportSanitized(ErrorArea.Database, error)
                        null
                    }
                    emit(
                        if (aligned == null) {
                            base
                        } else {
                            base.copy(
                                liked = aligned.liked,
                                recentlyPlayed = aligned.recentlyPlayed,
                                recentlyAdded = aligned.recentlyAdded,
                                mostPlayed = aligned.mostPlayed,
                                recentlyPicked = aligned.recentlyPicked,
                            )
                        },
                    )
                }.flowOn(folderContext)
            }.collect { counts ->
                _state.update { it.copy(home = counts) }
            }
        }
    }

    fun onPermissionResult(audioGranted: Boolean) {
        if (!audioGranted) {
            _state.update { it.copy(access = AccessState.NeedsPermission, loading = false, scanning = false, scanFailed = false) }
            return
        }
        val alreadyReady = _state.value.access == AccessState.Ready
        _state.update { it.copy(access = AccessState.Ready) }
        if (!alreadyReady) refresh(SyncReason.AfterPermission)
    }

    fun retryScan() = refresh(SyncReason.UserRefresh)

    fun rescan() = refresh(SyncReason.UserRefresh)

    fun cancelScan() {
        scanJob?.cancel()
    }

    fun setSongSort(sort: SongSort) {
        viewModelScope.launch { settings.setSongSort(sort) }
    }

    fun observeListSort(key: String): Flow<SongSort?> = settings.listSort(key)

    fun setListSort(key: String, sort: SongSort) {
        viewModelScope.launch { settings.setListSort(key, sort) }
    }

    fun setFolderSort(sort: FolderSort) {
        viewModelScope.launch { settings.setFolderSort(sort) }
    }

    fun setTelegramOnly(enabled: Boolean) {
        telegramOnly.value = enabled
        _state.update { it.copy(telegramOnly = enabled) }
    }

    fun setUnknownOnly(enabled: Boolean) {
        unknownOnly.value = enabled
        _state.update { it.copy(unknownOnly = enabled) }
    }

    fun hideFolder(path: String, label: String) {
        viewModelScope.launch { repository.hideFolder(path, label) }
    }

    fun play(copyId: String) {
        viewModelScope.launch {
            val loaded = readPlaybackLibrary(settings, repository, playFacts)
            songSort = loaded.sort
            hideDuplicates = settings.hideDuplicates.first()
            val rows = orderedRows()
            val index = rows.indexOfFirst { it.copy.id.value == copyId }
            if (index < 0) return@launch
            player.playVisible(
                visible = rows,
                index = index,
                rule = loaded.rule,
                context = QueueContext.Library(loaded.sort.token()),
                library = loaded.songs,
            )
        }
    }

    fun playNext(copyId: String) {
        viewModelScope.launch(Dispatchers.Main) {
            if (orderedRows().none { it.copy.id.value == copyId }) return@launch
            player.playNext(CopyId(copyId))
        }
    }

    fun addToQueue(copyId: String) {
        viewModelScope.launch(Dispatchers.Main) {
            if (orderedRows().none { it.copy.id.value == copyId }) return@launch
            player.addToQueue(CopyId(copyId))
        }
    }

    fun playAll(shuffle: Boolean) {
        viewModelScope.launch {
            val ids = repository.songIds(libraryQuery(), ordered = { rows -> sortedSongs(rows, songSort, stats = playFacts) })
            if (ids.isEmpty()) return@launch
            player.play(
                PlayRequest(
                    copyIds = ids,
                    startIndex = 0,
                    contextLabel = "library",
                    shuffle = shuffle,
                    context = QueueContext.Library(songSort.token()),
                ),
            )
        }
    }

    private fun refresh(reason: SyncReason) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _state.update { it.copy(loading = false, scanFailed = false) }
            try {
                val report = if (reason == SyncReason.UserRefresh) {
                    rescanLibrary.rescan()
                } else {
                    scanner.scan(reason)
                }
                if (reason == SyncReason.UserRefresh) found.tryEmit(report.kept)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // A failed scan (revoked permission, provider crash) must never take the app down.
                crashReporter.reportSanitized(ErrorArea.Scan, e)
                _state.update { it.copy(scanning = false, scanFailed = true) }
            }
        }
    }

    suspend fun indexOfCopy(copyId: String): Int? = repository.copyPosition(
        libraryQuery(),
        copyId,
        ordered = { rows -> sortedSongs(rows, songSort, stats = playFacts) },
    )

    private fun libraryQuery() = LibraryQuery(
        hideDuplicates = hideDuplicates,
        filter = if (telegramOnly.value) SourceFilter.Telegram else SourceFilter.All,
        unknownCredits = unknownCredits,
    )

    private suspend fun orderedRows(): List<LibraryRow> =
        sortedSongs(repository.songs(libraryQuery(), null, Int.MAX_VALUE).items, songSort, stats = playFacts)
}

private data class HomeCountInput(
    val slice: HomeLibrarySlice,
    val playlistCount: Int,
)

private object EmptySmartPlaylistSource : SmartPlaylistSource {
    override suspend fun rows(list: SmartList): List<SmartPlaylistRow> = emptyList()
}

private data class HomeLibrarySlice(
    val songs: List<LibraryRow>,
    val albumCount: Int,
    val artistCount: Int,
    val hideDuplicates: Boolean,
    val scan: LibraryScanFilter,
)
