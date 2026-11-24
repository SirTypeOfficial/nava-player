// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.TelegramMusicGroup
import io.github.sirtypeofficial.nava.library.folderShortcutUri
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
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
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.settings.SongSort
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn
import org.koin.core.context.GlobalContext

@Composable
fun TelegramGroupsRoute(
    onBack: () -> Unit,
    onGroup: (String) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel {
        TelegramGroupsViewModel(repository = koin.get(), settings = koin.get())
    }
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val pinsRepo = remember { koin.get<PinnedFolderRepository>() }
    val pinned by remember(pinsRepo) {
        pinsRepo.observe().map { rows -> rows.associateBy { it.key } }
    }.collectAsStateWithLifecycle(emptyMap())
    val scope = rememberCoroutineScope()
    WithSnackbar(Modifier.fillMaxSize()) { report ->
    val pinShortcut = rememberPinShortcut(report)
    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = stringResource(R.string.library_telegram), showTitle = true, onBack = onBack)
        if (groups.isEmpty()) {
            Text(
                text = stringResource(R.string.library_telegram_empty),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(groups, key = { it.id }, contentType = { "telegram-group" }) { group ->
                    val title = telegramGroupTitle(group.id, group.title)
                    TelegramGroupRow(
                        group,
                        pinned = pinned[group.id] != null,
                        onClick = { onGroup(group.id) },
                        onPin = { scope.launch { pinsRepo.pin(group.id, PinnedFolderKind.TelegramGroup, title) } },
                        onUnpin = { scope.launch { pinsRepo.unpin(group.id) } },
                        onAddToHome = {
                            pinShortcut(manualShortcutId(group.id), title, folderShortcutUri(group.id), emptyList())
                        },
                    )
                }
            }
        }
    }
    }
}

@Composable
fun TelegramGroupSongsRoute(
    groupId: String,
    onBack: () -> Unit,
    highlightCopyId: String? = null,
    autoPlay: Boolean = false,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel(key = groupId) {
        TelegramGroupSongsViewModel(
            groupId = groupId,
            repository = koin.get(),
            player = koin.get(),
            settings = koin.get(),
        )
    }
    val songs = viewModel.songs.collectAsLazyPagingItems()
    var played by rememberSaveable(groupId) { mutableStateOf(false) }
    LaunchedEffect(groupId, autoPlay) {
        if (autoPlay && !played) {
            played = true
            viewModel.playAll(false)
        }
    }
    val pinsRepo = remember { koin.get<PinnedFolderRepository>() }
    val pinned by remember(pinsRepo, groupId) {
        pinsRepo.observe().map { rows -> rows.any { it.key == groupId } }
    }.collectAsStateWithLifecycle(false)
    val scope = rememberCoroutineScope()
    val unknownTitle = stringResource(R.string.unknown_title)
    val unknownArtist = stringResource(R.string.unknown_artist)
    val title = telegramGroupTitle(groupId, "")
    WithSnackbar(Modifier.fillMaxSize()) { report ->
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
                        onPin = { scope.launch { pinsRepo.pin(groupId, PinnedFolderKind.TelegramGroup, title) } },
                        onUnpin = { scope.launch { pinsRepo.unpin(groupId) } },
                        onAddToHome = {
                            pinShortcut(
                                manualShortcutId(groupId),
                                title,
                                folderShortcutUri(groupId),
                                listOfNotNull(songs.peek(0)?.mediaStoreAlbumId),
                            )
                        },
                    )
                },
            )
            when {
                songs.loadState.refresh is LoadState.Loading && songs.itemCount == 0 ->
                    SkeletonLines(modifier = Modifier.weight(1f).fillMaxWidth())
                songs.itemCount == 0 && songs.loadState.refresh is LoadState.NotLoading ->
                    Text(
                        text = stringResource(R.string.library_telegram_empty),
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
                    AdaptiveHeader(albumId = coverAlbum) {
                        Text(
                            text = isolate(title),
                            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (songs.itemCount > 0) SongPlayActions(viewModel::playAll)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(
                            count = songs.itemCount,
                            key = { index -> songs.peek(index)?.copy?.id?.value ?: "tg-song-$index" },
                            contentType = { "song" },
                        ) { index ->
                            val row = songs[index] ?: return@items
                            val openSong = rememberLibraryTrackOpen(
                                row = row,
                                onPlayNext = { viewModel.playNext(row.copy.id.value) },
                                onAddToQueue = { viewModel.addToQueue(row.copy.id.value) },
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
private fun TelegramGroupRow(
    group: TelegramMusicGroup,
    pinned: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
    onAddToHome: () -> Unit,
) {
    val artist = telegramGroupTitle(group.id, group.title)
    val album = group.album.ifBlank { stringResource(R.string.unknown_album) }
    val from = group.sourceLabel
    val detail = if (from.isBlank()) album else stringResource(R.string.telegram_from_folder, from)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$artist. $album. $detail" }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Forum,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = NavaSpacing.md),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = isolate(artist),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            Text(
                text = isolate(if (from.isBlank()) album else "$album · $detail"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = pluralStringResource(R.plurals.song_count, group.count, group.count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        var menu by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.cd_pinned_options, telegramGroupTitle(group.id, group.title)))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                PinMenuItems(
                    pinned = pinned,
                    onPin = onPin,
                    onUnpin = onUnpin,
                    onAddToHome = onAddToHome,
                    onDismiss = { menu = false },
                )
            }
        }
    }
}

@Composable
internal fun telegramGroupTitle(id: String, fallback: String): String {
    val res = when (id) {
        "folder:audio" -> R.string.telegram_folder_audio
        "folder:documents" -> R.string.telegram_folder_documents
        "folder:files" -> R.string.telegram_folder_files
        "folder:music" -> R.string.telegram_folder_music
        "folder:download" -> R.string.telegram_folder_download
        "folder:other" -> R.string.library_telegram
        else -> null
    }
    return if (res != null) stringResource(res) else fallback.ifBlank { stringResource(R.string.library_telegram) }
}

private class TelegramGroupsViewModel(
    repository: LibraryRepository,
    settings: SettingsRepository,
) : ViewModel() {
    val groups = repository.observeTelegramGroups(settings.hideDuplicates)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

private class TelegramGroupSongsViewModel(
    private val groupId: String,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
) : ViewModel() {
    val songs = settings.hideDuplicates.flatMapLatest { hide ->
        repository.pagedSongs(LibraryQuery(telegramGroup = groupId, hideDuplicates = hide))
    }.cachedIn(viewModelScope)

    suspend fun indexOfCopy(copyId: String): Int? =
        indexOfOrderedCopy(rows().map { it.copy.id.value }, copyId)

    fun play(copyId: String) {
        viewModelScope.launch {
            val rule = NextUpRule.fromKey(settings.nextUpRule.first())
            val hide = settings.hideDuplicates.first()
            val all = repository.observeSongs().first().let { songs -> if (hide) songs.filter { it.isPreferred } else songs }
            val library = sortedSongs(all, settings.songSort.first())
            val rows = rows()
            val index = rows.indexOfFirst { it.copy.id.value == copyId }
            if (index < 0) return@launch
            player.playVisible(
                visible = rows,
                index = index,
                rule = rule,
                context = QueueContext.Folder(groupId),
                library = library,
            )
        }
    }

    fun playAll(shuffle: Boolean) {
        viewModelScope.launch {
            val rows = rows()
            if (rows.isEmpty()) return@launch
            player.play(
                PlayRequest(
                    copyIds = rows.map { it.copy.id },
                    startIndex = 0,
                    contextLabel = null,
                    shuffle = shuffle,
                    context = QueueContext.Folder(groupId),
                ),
            )
        }
    }

    fun playNext(copyId: String) {
        viewModelScope.launch {
            if (rows().none { it.copy.id.value == copyId }) return@launch
            player.playNext(CopyId(copyId))
        }
    }

    fun addToQueue(copyId: String) {
        viewModelScope.launch {
            if (rows().none { it.copy.id.value == copyId }) return@launch
            player.addToQueue(CopyId(copyId))
        }
    }

    private suspend fun rows(): List<LibraryRow> {
        val hide = settings.hideDuplicates.first()
        return repository.songs(LibraryQuery(telegramGroup = groupId, hideDuplicates = hide), null, Int.MAX_VALUE).items
    }
}
