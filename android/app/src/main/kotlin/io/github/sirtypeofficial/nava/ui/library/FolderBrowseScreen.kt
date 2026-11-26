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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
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
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.normalizePinKey
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.folderShortcutUri
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.ui.components.AdaptiveHeader
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.ScrollToCopyEffect
import io.github.sirtypeofficial.nava.ui.components.rememberCopyIndex
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import io.github.sirtypeofficial.nava.ui.components.DetailTopBar
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.ui.shell.ApplyShellScroll
import io.github.sirtypeofficial.nava.settings.SongSort
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import org.koin.core.context.GlobalContext
import io.github.sirtypeofficial.nava.ui.components.AlphabetEntry
import io.github.sirtypeofficial.nava.ui.components.AlphabetScroller
import io.github.sirtypeofficial.nava.ui.components.alphabetIndex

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
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.nav_folders),
                    style = NavaTokens.Type.screenTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        if (folders.isEmpty()) {
            Text(
                text = stringResource(R.string.search_folders_empty),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            val listState = rememberLazyListState()
            ApplyShellScroll(listState)
            val entries = remember(folders) { alphabetIndex(folders.map { it.name }) }
            Box(Modifier.fillMaxSize()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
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
            AlphabetScroller(entries, onJump = { index -> scope.launch { listState.scrollToItem(index) } },
                modifier = Modifier.align(Alignment.CenterEnd))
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
    val title = isolate(
        folderGroupTitle(folder, stringResource(R.string.settings_internal_storage)).ifBlank { folder },
    )
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val scope = rememberCoroutineScope()
        val pinShortcut = rememberPinShortcut(report)
        Column(modifier = Modifier.fillMaxSize()) {
            DetailTopBar(
                title = title,
                showTitle = true,
                onBack = onBack,
                actions = {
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
            )
            when {
                songs.loadState.refresh is LoadState.Loading && songs.itemCount == 0 ->
                    SkeletonLines(modifier = Modifier.weight(1f).fillMaxWidth())
                songs.itemCount == 0 && songs.loadState.refresh is LoadState.NotLoading ->
                    Text(
                        text = stringResource(R.string.search_folder_empty),
                        modifier = Modifier.padding(NavaSpacing.lg),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                else -> {
                    val listState = rememberLazyListState()
                    val playingId = LocalPlayingArt.current.copyId
                    val highlightIndex = rememberCopyIndex(highlightCopyId, viewModel::indexOfCopy)
                    val playingIndex = rememberCopyIndex(playingId, viewModel::indexOfCopy)
                    ScrollToCopyEffect(
                        listState,
                        highlightIndex,
                        reducedMotion(),
                        highlightCopyId,
                    ) { songs.itemCount }
                    val coverAlbum = songs.peek(0)?.mediaStoreAlbumId
                    val summary by viewModel.summary.collectAsStateWithLifecycle()
                    val labels by viewModel.labels.collectAsStateWithLifecycle()
                    val entries = remember(labels) { alphabetIndex(labels) }
                    AdaptiveHeader(albumId = coverAlbum) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        summary?.takeIf { it.songCount > 0 }?.let { s ->
                            val count = pluralStringResource(R.plurals.song_count, s.songCount, s.songCount)
                            val time = if (s.hours > 0) stringResource(R.string.folder_total_hours, s.hours, s.minutes)
                                       else stringResource(R.string.folder_total_minutes, s.minutes)
                            Text(
                                text = stringResource(R.string.folder_summary_line, count, time),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("folder_summary"),
                            )
                        }
                        if (songs.itemCount > 0) SongPlayActions(viewModel::playAll)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(
                            count = songs.itemCount,
                            key = { index -> songs.peek(index)?.copy?.id?.value ?: "folder-song-$index" },
                            contentType = { "song" },
                        ) { index ->
                            val row = songs[index] ?: return@items
                            val openSong = rememberLibraryTrackOpen(
                                row = row,
                                onPlayNext = {
                                    viewModel.playNext(row.copy.id.value)
                                    report(playNextMessage)
                                },
                                onAddToQueue = {
                                    viewModel.addToQueue(row.copy.id.value)
                                    report(queuedMessage)
                                },
                            )
                            TrackRow(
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
                    AlphabetScroller(entries, onJump = { index -> scope.launch { listState.scrollToItem(index) } },
                        modifier = Modifier.align(Alignment.CenterEnd))
                    JumpToNowPlayingButton(
                        listState = listState,
                        targetIndex = playingIndex,
                        itemCount = { songs.itemCount },
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                    }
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
    settings: SettingsRepository,
    io: CoroutineContext,
    pins: PinnedFolderRepository,
) : ViewModel() {
    val pinnedKeys: StateFlow<List<String>> = pins.observe().map { list -> list.map { it.key } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<LibraryFolder>> = combine(
        repository.observeSongs(),
        settings.libraryScan,
        settings.folderSort,
        settings.hideDuplicates,
        pins.observe(),
    ) { rows, filter, sort, hide, pinRows ->
        val visible = if (hide) rows.filter { it.isPreferred } else rows
        val keys = pinRows.map { it.key }
        pinnedFoldersFirst(sortFolders(aggregateFolders(visible, filter), sort, folderCollator()), keys)
    }.flowOn(io).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

internal class FolderSongsViewModel(
    private val folder: String,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
) : ViewModel() {
    val songs = settings.hideDuplicates.flatMapLatest { hide ->
        repository.pagedSongs(
            LibraryQuery(folderPrefix = folder, hideDuplicates = hide),
            ordered = { rows -> rows.sortedWith { left, right -> compareFileName(left, right) } },
        )
    }.cachedIn(viewModelScope)
    private val _summary = MutableStateFlow<FolderSummary?>(null)
    val summary: StateFlow<FolderSummary?> = _summary.asStateFlow()
    private var hideDuplicates = true
    private val _labels = MutableStateFlow<List<String>>(emptyList())
    val labels: StateFlow<List<String>> = _labels.asStateFlow()

    init {
        viewModelScope.launch {
            combine(settings.hideDuplicates, repository.observeSongs()) { hide, _ -> hide }
                .collect { hide ->
                    hideDuplicates = hide
                    val rows = orderedRows()
                    _summary.value = folderSummary(rows.map { it.copy.durationMs })
                    _labels.value = rows.map { it.copy.title.ifBlank { songFileName(it) } }
                }
        }
    }

    fun play(copyId: String) {
        viewModelScope.launch {
            val rule = NextUpRule.fromKey(settings.nextUpRule.first())
            val hide = settings.hideDuplicates.first()
            val all = repository.observeSongs().first().let { songs -> if (hide) songs.filter { it.isPreferred } else songs }
            val library = sortedSongs(all, settings.songSort.first())
            val rows = orderedRows()
            val index = rows.indexOfFirst { it.copy.id.value == copyId }
            if (index < 0) return@launch
            player.playVisible(
                visible = rows,
                index = index,
                rule = rule,
                context = QueueContext.Folder(folder),
                library = library,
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
        viewModelScope.launch {
            if (orderedRows().none { it.copy.id.value == copyId }) return@launch
            player.playNext(CopyId(copyId))
        }
    }

    fun addToQueue(copyId: String) {
        viewModelScope.launch {
            if (orderedRows().none { it.copy.id.value == copyId }) return@launch
            player.addToQueue(CopyId(copyId))
        }
    }

    suspend fun indexOfCopy(copyId: String): Int? =
        indexOfOrderedCopy(orderedRows().map { it.copy.id.value }, copyId)

    private suspend fun orderedRows() =
        repository.songs(LibraryQuery(folderPrefix = folder, hideDuplicates = hideDuplicates), null, Int.MAX_VALUE)
            .items
            .sortedWith { left, right -> compareFileName(left, right) }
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
