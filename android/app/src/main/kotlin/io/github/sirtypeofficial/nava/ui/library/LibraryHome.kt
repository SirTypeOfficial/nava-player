// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.folderShortcutUri
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.ui.access.AudioAccessBanner
import io.github.sirtypeofficial.nava.ui.playback.songClusterKey
import io.github.sirtypeofficial.nava.ui.playback.songPlayStat
import io.github.sirtypeofficial.nava.ui.shell.ApplyShellScroll
import io.github.sirtypeofficial.nava.library.SMART_LIST_SCREEN_LIMIT
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

data class LibraryHomeCounts(
    val liked: Int = 0,
    val playlists: Int = 0,
    val artists: Int = 0,
    val albums: Int = 0,
    val songs: Int = 0,
    val folders: Int = 0,
    val telegram: Int = 0,
    val recentlyPlayed: Int = 0,
    val recentlyAdded: Int = 0,
    val mostPlayed: Int = 0,
    val recentlyPicked: Int = 0,
)

internal fun libraryHomeCounts(
    songs: List<LibraryRow>,
    albumCount: Int,
    artistCount: Int,
    hideDuplicates: Boolean,
    scan: LibraryScanFilter,
    favoriteKeys: Set<String>,
    playlistCount: Int,
    stats: Map<String, ClusterPlayStat>,
    picks: List<String> = emptyList(),
): LibraryHomeCounts {
    val visible = if (hideDuplicates) songs.filter { it.isPreferred } else songs
    val likedKeys = visible.mapNotNull { row ->
        val cluster = row.copy.clusterId?.value
        val liked = (cluster != null && cluster in favoriteKeys) || row.copy.id.value in favoriteKeys
        if (liked) songClusterKey(row) else null
    }.distinct()
    val playedKeys = visible.mapNotNull { row ->
        if (songPlayStat(row, stats) != null) songClusterKey(row) else null
    }.distinct()
    val visibleIds = visible.map { it.copy.id.value }.toHashSet()
    return LibraryHomeCounts(
        liked = likedKeys.size,
        playlists = playlistCount,
        artists = artistCount,
        albums = albumCount,
        songs = visible.size,
        folders = aggregateFolders(visible, scan).size,
        telegram = visible.count {
            it.copy.source == SourceKind.Telegram || it.copy.source == SourceKind.TelegramDownloaded
        },
        recentlyPlayed = playedKeys.size.coerceAtMost(SMART_LIST_SCREEN_LIMIT),
        recentlyAdded = visible.size.coerceAtMost(SMART_LIST_SCREEN_LIMIT),
        mostPlayed = playedKeys.size.coerceAtMost(SMART_LIST_SCREEN_LIMIT),
        recentlyPicked = picks.distinct().count { it in visibleIds },
    )
}

@Composable
fun LibraryHomeRoute(
    onLiked: () -> Unit,
    onPlaylists: () -> Unit,
    onArtists: () -> Unit,
    onAlbums: () -> Unit,
    onSongs: () -> Unit,
    onFolders: () -> Unit,
    onTelegram: () -> Unit,
    onRecentlyPlayed: () -> Unit,
    onRecentlyAdded: () -> Unit = {},
    onMostPlayed: () -> Unit = {},
    onRecentlyPicked: () -> Unit = {},
    onSettings: () -> Unit,
    onOpenPinned: (PinnedCard) -> Unit = {},
) {
    val koin = remember { GlobalContext.get() }
    val pinsRepo = remember { koin.get<PinnedFolderRepository>() }
    val pins by pinsRepo.observeShown().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val viewModel = rememberLibraryViewModel()
    val onGrant = BindLibraryAccess(viewModel)
    val state by viewModel.state.collectAsStateWithLifecycle()
    WithSnackbar(Modifier.fillMaxSize()) { report ->
    val pinShortcut = rememberPinShortcut(report)
    LibraryHomeScreen(
        counts = state.home,
        needsPermission = state.access == AccessState.NeedsPermission,
        scanning = state.scanning,
        scanCount = state.scanDone,
        onGrant = onGrant,
        onLiked = onLiked,
        onPlaylists = onPlaylists,
        onArtists = onArtists,
        onAlbums = onAlbums,
        onSongs = onSongs,
        onFolders = onFolders,
        onTelegram = onTelegram,
        onRecentlyPlayed = onRecentlyPlayed,
        onRecentlyAdded = onRecentlyAdded,
        onMostPlayed = onMostPlayed,
        onRecentlyPicked = onRecentlyPicked,
        onSettings = onSettings,
        pinned = pins.map { it.toCard() },
        onOpenPinned = onOpenPinned,
        onPlayPinned = { card, shuffle ->
            scope.launch {
                playPinnedFolder(koin.get(), koin.get(), koin.get(), card.key, card.kind, shuffle)
            }
        },
        onUnpinPinned = { card -> scope.launch { pinsRepo.unpin(card.key) } },
        onShortcutPinned = { card ->
            pinShortcut(manualShortcutId(card.key), card.title, folderShortcutUri(card.key), card.albumIds)
        },
        onReorderPinned = { keys -> scope.launch { pinsRepo.reorder(keys) } },
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryHomeScreen(
    counts: LibraryHomeCounts,
    needsPermission: Boolean,
    scanning: Boolean,
    scanCount: Int = 0,
    onGrant: () -> Unit,
    onLiked: () -> Unit,
    onPlaylists: () -> Unit,
    onArtists: () -> Unit,
    onAlbums: () -> Unit,
    onSongs: () -> Unit,
    onFolders: () -> Unit,
    onTelegram: () -> Unit,
    onRecentlyPlayed: () -> Unit,
    onRecentlyAdded: () -> Unit = {},
    onMostPlayed: () -> Unit = {},
    onRecentlyPicked: () -> Unit = {},
    onSettings: () -> Unit,
    pinned: List<PinnedCard> = emptyList(),
    onOpenPinned: (PinnedCard) -> Unit = {},
    onPlayPinned: (PinnedCard, Boolean) -> Unit = { _, _ -> },
    onUnpinPinned: (PinnedCard) -> Unit = {},
    onShortcutPinned: (PinnedCard) -> Unit = {},
    onReorderPinned: (List<String>) -> Unit = {},
) {
    val listState = rememberLazyListState()
    ApplyShellScroll(listState)
    val rows = listOf(
        HomeRow("library_section_recently_played", R.string.playlist_recently_played, counts.recentlyPlayed, Icons.Filled.History, onRecentlyPlayed),
        HomeRow("library_section_recently_added", R.string.playlist_recently_added, counts.recentlyAdded, Icons.Filled.LibraryAdd, onRecentlyAdded),
        HomeRow("library_section_most_played", R.string.playlist_most_played, counts.mostPlayed, Icons.Filled.BarChart, onMostPlayed),
        HomeRow("library_section_recently_picked", R.string.search_recently_picked, counts.recentlyPicked, Icons.Filled.TouchApp, onRecentlyPicked),
        HomeRow("library_section_playlists", R.string.library_tab_playlists, counts.playlists, Icons.Filled.QueueMusic, onPlaylists),
        HomeRow("library_section_artists", R.string.library_tab_artists, counts.artists, Icons.Filled.Person, onArtists),
        HomeRow("library_section_albums", R.string.library_tab_albums, counts.albums, Icons.Filled.Album, onAlbums),
        HomeRow("library_section_songs", R.string.library_tab_songs, counts.songs, Icons.Filled.MusicNote, onSongs),
        HomeRow("library_section_telegram", R.string.source_telegram, counts.telegram, Icons.Filled.Forum, onTelegram),
    )
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.nav_library)) },
            actions = {
                IconButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings))
                }
            },
        )
        if (scanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = if (scanCount > 0) {
                    stringResource(R.string.library_scanning_songs, scanCount)
                } else {
                    stringResource(R.string.library_scanning_start)
                },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
            )
        }
        if (needsPermission) {
            AudioAccessBanner(onAllow = onGrant)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(NavaSpacing.lg),
        ) {
            item(key = "liked", contentType = "liked") {
                LikedSongsTile(count = counts.liked, onClick = onLiked)
            }
            items(rows, key = { it.tag }, contentType = { "section" }) { row ->
                LibraryHomeRow(row)
            }
        }
    }
}

private data class HomeRow(
    val tag: String,
    val title: Int,
    val count: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
private fun LikedSongsTile(count: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = NavaSpacing.md)
            .heightIn(min = NavaSpacing.xxl * 4)
            .clip(RoundedCornerShape(LocalNavaShapes.current.large))
            .background(Brush.linearGradient(listOf(scheme.primary, scheme.primary.copy(alpha = 0.72f))))
            .clickable(onClick = onClick, role = Role.Button)
            .testTag("library_liked_songs")
            .padding(NavaSpacing.lg),
    ) {
        Icon(
            Icons.Filled.Favorite,
            contentDescription = null,
            tint = scheme.onPrimary,
        )
        Text(
            text = stringResource(R.string.library_liked_songs),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onPrimary,
            modifier = Modifier.padding(top = NavaSpacing.sm),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onPrimary,
        )
    }
}

@Composable
private fun LibraryHomeRow(row: HomeRow) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(onClick = row.onClick, role = Role.Button)
            .testTag(row.tag)
            .semantics(mergeDescendants = true) { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            row.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(row.title),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = NavaSpacing.md),
        )
        Text(
            text = row.count.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
