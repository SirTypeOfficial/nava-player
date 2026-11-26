// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.library.sortingCollator
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.normalizePinKey
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.folderShortcutUri
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.SortSheetButton
import io.github.sirtypeofficial.nava.ui.components.LIST_PAGE_HEADER_ITEMS
import io.github.sirtypeofficial.nava.ui.components.ListPage
import io.github.sirtypeofficial.nava.ui.components.listContentIndex
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.ScrollToCopyEffect
import io.github.sirtypeofficial.nava.ui.components.rememberCopyIndex
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.readPlaybackLibrary
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import org.koin.core.context.GlobalContext

@Composable
fun FolderListRoute(
    onFolder: (String) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel {
        FolderListViewModel(koin.get(), koin.get(), koin.get<NavaDispatchers>().io, koin.get())
    }
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val pinnedKeys by viewModel.pinnedKeys.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val internal = stringResource(R.string.settings_internal_storage)
    val cover = folders.firstOrNull()?.covers?.firstOrNull()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    ListPage(
        title = stringResource(R.string.nav_folders),
        albumId = cover?.albumId,
        mediaStoreId = cover?.mediaStoreId,
        labels = folders.map { it.name },
        actions = {
            SortSheetButton(
                sort = (sort ?: SongSort()).toListSort(),
                onSort = { viewModel.setSort(it.toSongSort()) },
            )
        },
    ) {
        if (folders.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                Text(
                    text = stringResource(R.string.search_folders_empty),
                    modifier = Modifier.padding(NavaSpacing.lg),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            items(folders, key = { it.path }, contentType = { "folder" }) { folder ->
                val pinned = isFolderPinned(folder, pinnedKeys)
                FolderTreeRow(
                    folder = folder,
                    parent = folderSecondary(folder.path, internal),
                    onOpen = { onFolder(folder.path) },
                    onPlay = {
                        scope.launch {
                            playPinnedFolder(koin.get(), koin.get(), koin.get(), folder.path, PinnedFolderKind.Local, false)
                        }
                    },
                    onShuffle = {
                        scope.launch {
                            playPinnedFolder(koin.get(), koin.get(), koin.get(), folder.path, PinnedFolderKind.Local, true)
                        }
                    },
                    pinned = pinned,
                    onTogglePin = {
                        scope.launch {
                            val pins = koin.get<PinnedFolderRepository>()
                            if (pinned) pins.unpin(normalizePinKey(folder.path))
                            else pins.pin(normalizePinKey(folder.path), PinnedFolderKind.Local, folder.name)
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun FolderSongsRoute(
    folder: String,
    onBack: () -> Unit,
    highlightCopyId: String? = null,
    autoPlay: Boolean = false,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel(key = folder) {
        FolderSongsViewModel(
            folder = folder,
            repository = koin.get(),
            player = koin.get(),
            settings = koin.get(),
            playStats = koin.get<PlayStatsRepository>().observeStats(),
        )
    }
    val songs = viewModel.songs.collectAsLazyPagingItems()
    var played by rememberSaveable(folder) { mutableStateOf(false) }
    LaunchedEffect(folder, autoPlay) {
        if (autoPlay && !played) {
            played = true
            viewModel.playAll(false)
        }
    }
    val pinsRepo = remember { koin.get<PinnedFolderRepository>() }
    val pinned by remember(pinsRepo, folder) {
        pinsRepo.observe().map { rows -> rows.any { it.key == folder } }
    }.collectAsStateWithLifecycle(false)
    val unknownTitle = stringResource(R.string.unknown_title)
    val unknownArtist = stringResource(R.string.unknown_artist)
    val playNextMessage = stringResource(R.string.snackbar_play_next)
    val queuedMessage = stringResource(R.string.snackbar_added_to_queue)
    val rawTitle = folderGroupTitle(folder, stringResource(R.string.settings_internal_storage)).ifBlank { folder }
    val title = isolate(rawTitle)
    val listState = rememberLazyListState()
    val playingId = LocalPlayingArt.current.copyId
    val highlightIndex = rememberCopyIndex(highlightCopyId, viewModel::indexOfCopy)
    val playingIndex = rememberCopyIndex(playingId, viewModel::indexOfCopy)
    ScrollToCopyEffect(
        listState,
        highlightIndex?.let { listContentIndex(it) },
        reducedMotion(),
        highlightCopyId,
    ) { songs.itemCount + LIST_PAGE_HEADER_ITEMS }
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val scope = rememberCoroutineScope()
        val pinShortcut = rememberPinShortcut(report)
        ListPage(
            title = rawTitle,
            onBack = onBack,
            albumId = if (songs.itemCount > 0) songs.peek(0)?.mediaStoreAlbumId else null,
            mediaStoreId = if (songs.itemCount > 0) songs.peek(0)?.mediaStoreId else null,
            playEnabled = songs.itemCount > 0,
            playDescription = stringResource(R.string.action_play_all),
            onPlay = { viewModel.playAll(false) },
            onShuffle = { viewModel.playAll(true) },
            labels = labels,
            listState = listState,
            actions = {
                SortSheetButton(
                    sort = (sort ?: SongSort()).toListSort(),
                    onSort = { viewModel.setSort(it.toSongSort()) },
                )
                FolderOverflow(
                    description = stringResource(R.string.cd_pinned_options, title),
                    pinned = pinned,
                    onPin = { scope.launch { pinsRepo.pin(folder, PinnedFolderKind.Local, title) } },
                    onUnpin = { scope.launch { pinsRepo.unpin(folder) } },
                    onAddToHome = {
                        pinShortcut(
                            manualShortcutId(folder),
                            title,
                            folderShortcutUri(folder),
                            listOfNotNull(songs.peek(0)?.mediaStoreAlbumId),
                        )
                    },
                    onHide = viewModel::hideFolder,
                )
            },
            headerExtras = {
                summary?.takeIf { it.songCount > 0 }?.let { stats ->
                    val count = pluralStringResource(R.plurals.song_count, stats.songCount, stats.songCount)
                    val time = if (stats.hours > 0) {
                        stringResource(R.string.folder_total_hours, stats.hours, stats.minutes)
                    } else {
                        stringResource(R.string.folder_total_minutes, stats.minutes)
                    }
                    Text(
                        text = stringResource(R.string.folder_summary_line, count, time),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("folder_summary"),
                    )
                }
            },
            overlay = {
                JumpToNowPlayingButton(
                    listState = listState,
                    targetIndex = playingIndex?.let { listContentIndex(it) },
                    itemCount = { songs.itemCount + LIST_PAGE_HEADER_ITEMS },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            },
        ) {
            when {
                songs.loadState.refresh is LoadState.Loading && songs.itemCount == 0 ->
                    item(key = "loading", contentType = "loading") {
                        SkeletonLines(modifier = Modifier.fillMaxWidth())
                    }
                songs.itemCount == 0 && songs.loadState.refresh is LoadState.NotLoading ->
                    item(key = "empty", contentType = "empty") {
                        Text(
                            text = stringResource(R.string.search_folder_empty),
                            modifier = Modifier.padding(NavaSpacing.lg),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                else -> items(
                    count = songs.itemCount,
                    key = { index -> songs.peek(index)?.copy?.id?.value ?: "folder-song-$index" },
                    contentType = { "song" },
                ) { index ->
                    val row = songs[index] ?: return@items
                    val openSong = rememberLibraryTrackOpen(
                        row = row,
                        onPlayNext = {
                            report(playNextMessage)
                            viewModel.playNext(row.copy.id.value)
                        },
                        onAddToQueue = {
                            report(queuedMessage)
                            viewModel.addToQueue(row.copy.id.value)
                        },
                    )
                    TrackRow(
                        modifier = navaItemPlacement(),
                        selected = row.copy.id.value == highlightCopyId || row.copy.id.value == playingId,
                        title = row.copy.title.ifBlank { unknownTitle },
                        artist = creditLabel(row.copy.artists.joinToString(), stringResource(R.string.credits_unknown), unknownArtist),
                        durationMs = row.copy.durationMs,
                        albumId = row.mediaStoreAlbumId,
                        mediaStoreId = row.mediaStoreId,
                        sourceLabel = trackSourceLabel(row.copy.source, row.documentUri),
                        onClick = { viewModel.play(row.copy.id.value) },
                        onLongClick = openSong,
                        trailing = { TrackMenuButton(openSong) },
                        swipe = row.toSongSwipe(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun FolderTreeRow(
    folder: LibraryFolder,
    parent: String,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    pinned: Boolean = false,
    onTogglePin: () -> Unit = {},
) {
    val count = pluralStringResource(R.plurals.song_count, folder.songCount, folder.songCount)
    val description = stringResource(R.string.home_open_cd, folder.name) + ". " + parent + ". " + count
    val drag = remember { Animatable(0f) }
    val rowScope = rememberCoroutineScope()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .graphicsLayer { translationX = drag.value }
            .pointerInput(onTogglePin) {
                val dragLimit = 160.dp.toPx()
                val pinThreshold = 96.dp.toPx()
                var totalX = 0f
                var totalY = 0f
                detectHorizontalDragGestures(
                    onDragStart = { _ ->
                        totalX = 0f
                        totalY = 0f
                    },
                    onHorizontalDrag = { change, amount ->
                        totalX += amount
                        if (totalX > 0f) {
                            change.consume()
                            rowScope.launch { drag.snapTo((totalX / 2f).coerceAtMost(dragLimit)) }
                        }
                    },
                    onDragEnd = {
                        if (folderSwipeTogglesPin(totalX, totalY, pinThreshold)) onTogglePin()
                        rowScope.launch { drag.animateTo(0f) }
                    },
                    onDragCancel = { rowScope.launch { drag.animateTo(0f) } },
                )
            }
            .clickable(onClick = onOpen)
            .semantics { contentDescription = description }
            .testTag("folder_row_${folder.path}")
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        FolderArtwork(folder.covers, Modifier.size(NavaSpacing.touch))
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
            ) {
                Text(
                    text = isolate(folder.name),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pinned) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = stringResource(R.string.library_pinned_section),
                        modifier = Modifier.size(16.dp).testTag("folder_pin_${folder.path}"),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (parent.isNotBlank()) {
                Text(
                    text = isolate(parent),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("folder_parent_${folder.path}"),
                )
            }
            Text(
                text = count,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onPlay) {
            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.cd_pinned_play, folder.name))
        }
        IconButton(onClick = onShuffle) {
            Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.cd_pinned_shuffle, folder.name))
        }
    }
}

private class FolderListViewModel(
    repository: LibraryRepository,
    private val settings: SettingsRepository,
    io: CoroutineContext,
    pins: PinnedFolderRepository,
) : ViewModel() {
    val pinnedKeys: StateFlow<List<String>> = pins.observe().map { list -> list.map { it.key } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sort: StateFlow<SongSort?> = settings.listSort(ListSortKeys.FOLDERS)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val folders: StateFlow<List<LibraryFolder>> = settings.listSort(ListSortKeys.FOLDERS).flatMapLatest { listSort ->
        combine(
            repository.observeSongs(),
            settings.libraryScan,
            settings.folderSort,
            settings.hideDuplicates,
            pins.observe(),
        ) { rows, filter, sort, hide, pinRows ->
            val visible = if (hide) rows.filter { it.isPreferred } else rows
            val keys = pinRows.map { it.key }
            val aggregated = aggregateFolders(visible, filter)
            val ordered = if (listSort == null) {
                sortFolders(aggregated, sort, folderCollator())
            } else {
                sortLibraryFolders(aggregated, listSort.toListSort(), sortingCollator())
            }
            pinnedFoldersFirst(ordered, keys)
        }
    }.flowOn(io).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSort(sort: SongSort) {
        viewModelScope.launch { settings.setListSort(ListSortKeys.FOLDERS, sort) }
    }
}

internal class FolderSongsViewModel(
    private val folder: String,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
    private val playStats: Flow<Map<String, ClusterPlayStat>> = flowOf(emptyMap()),
) : ViewModel() {
    private val sortKey = ListSortKeys.folder(folder)
    val sort: StateFlow<SongSort?> = settings.listSort(sortKey)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private var activeSort: SongSort? = null
    private var activeStats: Map<String, ClusterPlayStat> = emptyMap()
    val songs = combine(settings.hideDuplicates, settings.listSort(sortKey), playStats) { hide, sort, stats ->
        Triple(hide, sort, stats)
    }.flatMapLatest { (hide, sort, stats) ->
        repository.pagedSongs(
            LibraryQuery(folderPrefix = folder, hideDuplicates = hide),
            ordered = { rows -> orderFolderSongs(rows, sort, stats) },
        )
    }.cachedIn(viewModelScope)
    private val _summary = MutableStateFlow<FolderSummary?>(null)
    val summary: StateFlow<FolderSummary?> = _summary.asStateFlow()
    private var hideDuplicates = true
    private val _labels = MutableStateFlow<List<String>>(emptyList())
    val labels: StateFlow<List<String>> = _labels.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                settings.hideDuplicates,
                settings.listSort(sortKey),
                repository.observeSongs(),
                playStats,
            ) { hide, sort, _, stats ->
                hide to sort to stats
            }.collect { (hideSort, stats) ->
                    val (hide, sort) = hideSort
                    hideDuplicates = hide
                    activeSort = sort
                    activeStats = stats
                    val rows = orderedRows()
                    _summary.value = folderSummary(rows.map { it.copy.durationMs })
                    _labels.value = rows.map { it.copy.title.ifBlank { songFileName(it) } }
                }
        }
    }

    fun setSort(sort: SongSort) {
        viewModelScope.launch { settings.setListSort(sortKey, sort) }
    }

    fun play(copyId: String) {
        viewModelScope.launch {
            val loaded = readPlaybackLibrary(settings, repository)
            hideDuplicates = settings.hideDuplicates.first()
            val rows = orderedRows()
            val index = rows.indexOfFirst { it.copy.id.value == copyId }
            if (index < 0) return@launch
            player.playVisible(
                visible = rows,
                index = index,
                rule = loaded.rule,
                context = QueueContext.Folder(folder),
                library = loaded.songs,
            )
        }
    }

    fun hideFolder() {
        viewModelScope.launch { repository.hideFolder(folder, folder) }
    }

    fun playAll(shuffle: Boolean) {
        viewModelScope.launch {
            val rows = orderedRows()
            if (rows.isEmpty()) return@launch
            player.play(
                PlayRequest(
                    copyIds = rows.map { it.copy.id },
                    startIndex = 0,
                    contextLabel = null,
                    shuffle = shuffle,
                    context = QueueContext.Folder(folder),
                ),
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

    suspend fun indexOfCopy(copyId: String): Int? =
        indexOfOrderedCopy(orderedRows().map { it.copy.id.value }, copyId)

    private suspend fun orderedRows() =
        orderFolderSongs(
            repository.songs(LibraryQuery(folderPrefix = folder, hideDuplicates = hideDuplicates), null, Int.MAX_VALUE).items,
            activeSort,
            activeStats,
        )

    private fun orderFolderSongs(
        rows: List<LibraryRow>,
        sort: SongSort?,
        stats: Map<String, ClusterPlayStat>,
    ): List<LibraryRow> =
        if (sort == null) {
            rows.sortedWith { left, right -> compareFileName(left, right) }
        } else {
            sortedSongs(rows, sort, stats = stats)
        }
}

@Composable
internal fun FolderOverflow(
    description: String,
    pinned: Boolean,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
    onAddToHome: () -> Unit,
    onHide: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = description)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            PinMenuItems(
                pinned = pinned,
                onPin = onPin,
                onUnpin = onUnpin,
                onAddToHome = onAddToHome,
                onDismiss = { open = false },
            )
            if (onHide != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_hide)) },
                    onClick = {
                        open = false
                        onHide()
                    },
                )
            }
        }
    }
}
