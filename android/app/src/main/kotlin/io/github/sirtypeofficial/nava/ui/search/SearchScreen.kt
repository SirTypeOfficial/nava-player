// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.BuildConfig
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.GlassRender
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaGlass
import io.github.sirtypeofficial.nava.designsystem.NavaMotion
import io.github.sirtypeofficial.nava.designsystem.glassLayers
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.songActionReporter
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import kotlinx.coroutines.Dispatchers
import org.koin.core.context.GlobalContext

/** Submitted queries shown under an empty field. The store may keep a few more. */
internal const val SEARCH_SUGGESTION_LIMIT = 8

private const val SEARCH_LOG_TAG = "NavaSearch"

/** Slide and fade of the field. Zero when motion is reduced or intensity is off. */
fun searchOverlayDurationMs(motion: NavaMotion): Int = motion.durationMs(motion.shortMs)

/**
 * Backdrop blur for the screen under the scrim.
 * Only Liquid Glass on API 31+ blurs. Every other case stays a plain scrim.
 */
fun searchBackdropBlur(style: NavaDesignStyle, sdkInt: Int, glass: NavaGlass): Dp {
    if (style != NavaDesignStyle.LiquidGlass) return NoBlur
    val layers = glassLayers(sdkInt, glass)
    return if (layers.render == GlassRender.Blur) layers.blur else NoBlur
}

private val NoBlur = Dp(0f)

@Composable
fun searchOverlayEnter(): EnterTransition {
    val ms = searchOverlayDurationMs(LocalNavaMotion.current)
    if (ms == 0) return EnterTransition.None
    return fadeIn(tween(ms, easing = LinearOutSlowInEasing)) +
        slideInVertically(tween(ms, easing = LinearOutSlowInEasing)) { full -> -full / 3 }
}

@Composable
fun searchOverlayExit(): ExitTransition {
    val ms = searchOverlayDurationMs(LocalNavaMotion.current)
    if (ms == 0) return ExitTransition.None
    return fadeOut(tween(ms, easing = FastOutLinearInEasing)) +
        slideOutVertically(tween(ms, easing = FastOutLinearInEasing)) { full -> -full / 3 }
}

@Composable
fun SearchOverlayLayer(
    open: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = open,
        modifier = modifier,
        enter = searchOverlayEnter(),
        exit = searchOverlayExit(),
    ) {
        content()
    }
}

/** Deep link and shortcut land here, then the shell removes the route. */
@Composable
fun SearchEntry(onArrive: () -> Unit) {
    LaunchedEffect(Unit) { onArrive() }
}

@Composable
fun SearchRoute(
    focusRequest: Int,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val store = remember { ViewModelStore() }
    DisposableEffect(store) {
        onDispose { store.clear() }
    }
    val owner = remember(store) {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        val koin = remember { GlobalContext.get() }
        val viewModel = viewModel {
            SearchViewModel(
                repository = koin.get(),
                player = koin.get(),
                settings = koin.get(),
                computeContext = Dispatchers.Default,
                resultTiming = ::logSearchTiming,
            )
        }
        val state by viewModel.state.collectAsStateWithLifecycle()
        val songs = viewModel.songs.collectAsLazyPagingItems()
        SearchScreen(
            state = state,
            songs = songs,
            focusRequest = focusRequest,
            onQuery = viewModel::onQueryChange,
            onSubmit = viewModel::submitQuery,
            onClear = viewModel::clear,
            onPlay = viewModel::playAt,
            onPlayNext = viewModel::playNextAt,
            onAddToQueue = viewModel::addToQueueAt,
            onRemoveRecent = viewModel::removeRecent,
            onClearRecent = viewModel::clearRecent,
            onAlbum = onAlbum,
            onArtist = onArtist,
            onDismiss = onDismiss,
        )
    }
}

private fun logSearchTiming(elapsedMs: Long) {
    if (BuildConfig.DEBUG) Log.d(SEARCH_LOG_TAG, "query→results ${elapsedMs}ms")
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    songs: LazyPagingItems<LibraryRow>,
    onQuery: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onPlay: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onDismiss: () -> Unit,
    focusRequest: Int = 0,
) {
    val spacing = LocalNavaSpacing.current
    val shapes = LocalNavaShapes.current
    val colors = LocalNavaTokens.current.colors
    val focusRequester = remember { FocusRequester() }
    val releaseFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val closeLabel = stringResource(R.string.action_close)
    val scrimInteraction = remember { MutableInteractionSource() }
    var imeDismiss by remember { mutableIntStateOf(0) }
    val dismiss = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        onDismiss()
    }
    val submit = {
        onSubmit()
        // clearFocus() returns focus to this overlay, which gives it straight back to the field.
        // Parking focus on another node is what actually drops the IME.
        imeDismiss++
        releaseFocus.requestFocus()
        keyboard?.hide()
    }
    LaunchedEffect(imeDismiss) {
        if (imeDismiss == 0) return@LaunchedEffect
        releaseFocus.requestFocus()
        keyboard?.hide()
    }
    LaunchedEffect(focusRequest) {
        withFrameNanos { }
        focusRequester.requestFocus()
        keyboard?.show()
    }
    BackHandler(onBack = dismiss)
    WithSnackbar(
        Modifier
            .fillMaxSize()
            .semantics { testTag = "search-overlay" },
    ) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        val count = state.songCount + state.albums.size + state.artists.size
        val announcement = stringResource(R.string.search_results_count, count)
        val suggestions = state.recent.take(SEARCH_SUGGESTION_LIMIT)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            Box(
                Modifier
                    .focusRequester(releaseFocus)
                    .focusable(),
            )
            TextField(
                value = state.query,
                onValueChange = onQuery,
                modifier = Modifier
                    .statusBarsPadding()
                    .focusRequester(focusRequester)
                    .onFocusChanged { state ->
                        if (state.isFocused) keyboard?.show()
                    }
                    .fillMaxWidth()
                    .heightIn(min = spacing.touch)
                    .padding(horizontal = spacing.lg, vertical = spacing.sm)
                    .semantics { testTag = "search-field" },
                singleLine = true,
                shape = RoundedCornerShape(shapes.pill),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.elevated,
                    unfocusedContainerColor = colors.elevated,
                    disabledContainerColor = colors.elevated,
                    focusedIndicatorColor = colors.elevated,
                    unfocusedIndicatorColor = colors.elevated,
                    disabledIndicatorColor = colors.elevated,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.primary,
                    focusedPlaceholderColor = colors.textSecondary,
                    unfocusedPlaceholderColor = colors.textSecondary,
                ),
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.semantics { testTag = "search-clear" },
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
            )
            if (state.loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primary,
                    trackColor = colors.elevated,
                )
            }
            if (state.query.isBlank()) {
                if (suggestions.isNotEmpty()) {
                    SearchSuggestions(
                        recent = suggestions,
                        onOpenRecent = { query ->
                            onQuery(query)
                            submit()
                        },
                        onRemoveRecent = onRemoveRecent,
                        onClearRecent = onClearRecent,
                        modifier = Modifier.heightIn(max = spacing.touch * (suggestions.size + 1)),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(colors.scrim)
                        .clickable(
                            interactionSource = scrimInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = dismiss,
                        )
                        .semantics {
                            testTag = "search-scrim"
                            contentDescription = closeLabel
                        },
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(colors.surface)
                        .semantics { testTag = "search-results" },
                ) {
                    if (state.hasResult) {
                        Text(
                            text = announcement,
                            modifier = Modifier
                                .padding(horizontal = spacing.lg)
                                .semantics {
                                    liveRegion = LiveRegionMode.Polite
                                    contentDescription = announcement
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    when {
                        state.loading &&
                            songs.itemCount == 0 &&
                            state.albums.isEmpty() &&
                            state.artists.isEmpty() -> SkeletonLines(modifier = Modifier.fillMaxSize())
                        state.hasResult && !state.loading && count == 0 && songs.loadState.refresh !is LoadState.Loading -> Text(
                            text = stringResource(R.string.empty_search_title),
                            modifier = Modifier.padding(spacing.lg),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                        )
                        else -> SearchResults(
                            state = state,
                            songs = songs,
                            onPlay = { index ->
                                onPlay(index)
                                if (searchHitClosesOverlay(SearchHit.Song)) dismiss()
                            },
                            playNext = playNext,
                            addToQueue = addToQueue,
                            onAlbum = { id ->
                                if (searchHitClosesOverlay(SearchHit.Album)) dismiss()
                                onAlbum(id)
                            },
                            onArtist = { id ->
                                if (searchHitClosesOverlay(SearchHit.Artist)) dismiss()
                                onArtist(id)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Playing a song leaves the overlay up. Opening an album or artist closes it. */
internal fun searchHitClosesOverlay(hit: SearchHit): Boolean = hit != SearchHit.Song

internal enum class SearchHit { Song, Album, Artist }

@Composable
private fun SearchSuggestions(
    recent: List<String>,
    onOpenRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalNavaSpacing.current
    val colors = LocalNavaTokens.current.colors
    val region = stringResource(R.string.search_recent)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .background(colors.elevated)
            .semantics { contentDescription = region },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onClearRecent,
                modifier = Modifier
                    .heightIn(min = spacing.touch)
                    .semantics { testTag = "search-recent-clear" },
            ) {
                Text(stringResource(R.string.search_clear_recent))
            }
        }
        recent.forEachIndexed { index, query ->
            val shown = isolate(query)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.touch),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.touch)
                        .clickable(role = Role.Button, onClick = { onOpenRecent(query) })
                        .padding(horizontal = spacing.lg, vertical = spacing.sm)
                        .semantics { testTag = "search-recent-$index" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = colors.primary,
                    )
                    Text(
                        text = shown,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { onRemoveRecent(query) },
                    modifier = Modifier.semantics { testTag = "search-recent-remove-$index" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.search_remove_recent, shown),
                        tint = colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    state: SearchUiState,
    songs: LazyPagingItems<LibraryRow>,
    onPlay: (Int) -> Unit,
    playNext: (Int) -> Unit,
    addToQueue: (Int) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        if (state.songCount > 0 || songs.itemCount > 0) {
            item(key = "songs-label", contentType = "label") { SectionLabel(R.string.library_tab_songs) }
            items(
                count = songs.itemCount,
                key = { index -> songs.peek(index)?.copy?.id?.value?.let { "s-$it" } ?: "s-$index" },
                contentType = { _ -> "song" },
            ) { index ->
                val row = songs[index] ?: return@items
                val openSong = rememberLibraryTrackOpen(
                    row = row,
                    onPlayNext = { playNext(index) },
                    onAddToQueue = { addToQueue(index) },
                )
                TrackRow(
                    modifier = navaItemPlacement(),
                    title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                    artist = creditLabel(
                        row.copy.artists.joinToString(),
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                    durationMs = row.copy.durationMs,
                    albumId = row.mediaStoreAlbumId,
                    mediaStoreId = row.mediaStoreId,
                    sourceLabel = trackSourceLabel(row.copy.source, row.documentUri),
                    onClick = { onPlay(index) },
                    onLongClick = openSong,
                    trailing = { TrackMenuButton(openSong) },
                    swipe = row.toSongSwipe(),
                )
            }
            if (songs.loadState.append is LoadState.Loading) {
                item(key = "songs-append", contentType = "append") {
                    SkeletonLines(rows = 2, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (state.albums.isNotEmpty()) {
            item(key = "albums-label", contentType = "label") { SectionLabel(R.string.library_tab_albums) }
            itemsIndexed(state.albums, key = { _, album -> "al-${album.id.value}" }, contentType = { _, _ -> "album" }) { _, album ->
                TrackRow(
                    modifier = navaItemPlacement(),
                    title = creditLabel(
                        album.title,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_album),
                    ),
                    artist = creditLabel(
                        album.artistName,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                    durationMs = null,
                    albumId = album.mediaStoreAlbumId,
                    onClick = { onAlbum(album.id.value) },
                )
            }
        }
        if (state.artists.isNotEmpty()) {
            item(key = "artists-label", contentType = "label") { SectionLabel(R.string.library_tab_artists) }
            itemsIndexed(state.artists, key = { _, artist -> "ar-${artist.id.value}" }, contentType = { _, _ -> "artist" }) { _, artist ->
                TrackRow(
                    modifier = navaItemPlacement(),
                    title = creditLabel(
                        artist.name,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                    artist = "",
                    durationMs = null,
                    onClick = { onArtist(artist.id.value) },
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(label: Int) {
    val spacing = LocalNavaSpacing.current
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm),
        style = MaterialTheme.typography.titleMedium,
        color = LocalNavaTokens.current.colors.textPrimary,
    )
}
