// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.HeaderVariant
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.albumArtPalette
import io.github.sirtypeofficial.nava.designsystem.collapsedTitleAlpha
import io.github.sirtypeofficial.nava.designsystem.expandedTitleAlpha
import io.github.sirtypeofficial.nava.designsystem.headerCollapseFraction
import io.github.sirtypeofficial.nava.designsystem.headerContrast
import io.github.sirtypeofficial.nava.designsystem.headerParallaxPx
import io.github.sirtypeofficial.nava.designsystem.headerScrollOffsetPx
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.player.rememberArtworkAccent
import io.github.sirtypeofficial.nava.ui.player.rememberArtworkColorsEnabled
import io.github.sirtypeofficial.nava.ui.shell.ApplyShellScroll
import kotlinx.coroutines.launch

/** Lazy items inserted above the caller's rows. Alphabet indexes do not include this. */
const val LIST_PAGE_HEADER_ITEMS = 1

/** Lazy index of a content row. [labelIndex] is the index in the [ListPage] labels list. */
fun listContentIndex(labelIndex: Int, headerItems: Int = LIST_PAGE_HEADER_ITEMS): Int =
    labelIndex + headerItems

/**
 * Titles for the side scroller, one per loaded paging row.
 * Blank entries are skipped by [alphabetIndex].
 */
@Composable
fun <T : Any> pagingTitles(items: LazyPagingItems<T>, title: (T) -> String): List<String> {
    val count = items.itemCount
    val refresh = items.loadState.refresh
    val append = items.loadState.append
    return remember(count, refresh, append) {
        List(count) { index -> items.peek(index)?.let(title).orEmpty() }
    }
}

/**
 * One list page: art gradient, collapsing title, soft play and shuffle, compact rows, alphabet scroller.
 * The header item scrolls away. Title alpha and artwork parallax are draw-layer only.
 * [labels] line up with the rows emitted in [content], in order. The header is not one of them.
 */
@Composable
fun ListPage(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    albumId: Long? = null,
    mediaStoreId: Long? = null,
    playEnabled: Boolean = true,
    playDescription: String = "",
    onPlay: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
    labels: List<String> = emptyList(),
    listState: LazyListState = rememberLazyListState(),
    belowBar: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    headerExtras: @Composable ColumnScope.() -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val tokens = LocalNavaTokens.current
    val header = tokens.header
    val motion = LocalNavaMotion.current
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current
    val range = header.expanded - header.collapsed
    val rangePx = with(density) { range.toPx() }
    val parallaxPx = with(density) { header.parallax.toPx() }
    val offsetPx = remember { mutableFloatStateOf(0f) }
    val connection = remember(listState, rangePx) {
        ListHeaderConnection(listState, rangePx, offsetPx)
    }
    LaunchedEffect(listState, rangePx) {
        snapshotFlow {
            headerScrollOffsetPx(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                rangePx,
            )
        }.collect { offsetPx.floatValue = it }
    }
    ApplyShellScroll(listState)
    val colorsOn = rememberArtworkColorsEnabled()
    val sampledRaw = rememberArtworkAccent(albumId)
    val variant = tokens.variants.header
    val sampled = if (colorsOn && variant == HeaderVariant.ArtGradient) {
        sampledRaw?.let(::Color)
    } else {
        null
    }
    val palette = albumArtPalette(
        sampled = sampled,
        enabled = sampled != null,
        surface = tokens.colors.background,
        elevated = tokens.colors.elevated,
        onSurface = tokens.colors.textPrimary,
        blurFraction = 0f,
        sdkInt = 1,
    )
    val barTop = when (variant) {
        HeaderVariant.Flat -> tokens.colors.elevated
        HeaderVariant.AuroraMesh -> tokens.colors.primary
        HeaderVariant.ArtGradient -> palette.headerTop
    }
    val onHeader = when (variant) {
        HeaderVariant.Flat -> tokens.colors.textPrimary
        HeaderVariant.AuroraMesh -> headerContrast(
            tokens.colors.primary,
            tokens.colors.background,
            tokens.colors.textPrimary,
        ).onTop
        HeaderVariant.ArtGradient -> palette.headerOn
    }
    val gradient = when (variant) {
        HeaderVariant.Flat -> Brush.verticalGradient(listOf(tokens.colors.elevated, tokens.colors.elevated))
        HeaderVariant.AuroraMesh -> Brush.verticalGradient(
            listOf(tokens.colors.primary, tokens.colors.secondary, tokens.colors.accent, tokens.colors.background),
        )
        HeaderVariant.ArtGradient -> Brush.verticalGradient(listOf(palette.headerTop, tokens.colors.background))
    }
    val showArt = variant != HeaderVariant.Flat && rowArtworkRequest(albumId, mediaStoreId) != null
    val safeTitle = isolate(title)
    val safeSubtitle = subtitle?.takeIf { it.isNotBlank() }?.let(::isolate)
    val entries = remember(labels) { alphabetIndex(labels) }
    val scope = rememberCoroutineScope()
    val endInset = if (entries.size >= 2) tokens.spacing.xl else 0.dp

    Box(modifier.fillMaxSize().testTag("list_page")) {
        Column(Modifier.fillMaxSize()) {
            ListPageBar(
                title = safeTitle,
                status = status,
                collapsed = header.collapsed,
                barTop = barTop,
                surface = tokens.colors.surface,
                titleColor = tokens.colors.textPrimary,
                offsetPx = offsetPx,
                rangePx = rangePx,
                onBack = onBack,
                actions = actions,
            )
            belowBar()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().nestedScroll(connection),
                    contentPadding = PaddingValues(end = endInset),
                ) {
                    item(key = "list-page-header", contentType = "header") {
                        ListPageExpanded(
                            minHeight = range,
                            title = safeTitle,
                            subtitle = safeSubtitle,
                            onHeader = onHeader,
                            gradient = gradient,
                            showArt = showArt,
                            albumId = albumId,
                            mediaStoreId = mediaStoreId,
                            offsetPx = offsetPx,
                            rangePx = rangePx,
                            parallaxPx = parallaxPx,
                            reduceMotion = motion.reduceMotion,
                            playEnabled = playEnabled,
                            playDescription = playDescription,
                            onPlay = onPlay,
                            onShuffle = onShuffle,
                            headerExtras = headerExtras,
                        )
                    }
                    content()
                }
                if (entries.size >= 2) {
                    AlphabetScroller(
                        entries = entries,
                        onJump = { index ->
                            scope.launch { listState.scrollToItem(listContentIndex(index)) }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = tokens.spacing.sm, bottom = tokens.spacing.touch),
                    )
                }
                overlay()
            }
        }
    }
}

@Composable
private fun ListPageBar(
    title: String,
    status: Dp,
    collapsed: Dp,
    barTop: Color,
    surface: Color,
    titleColor: Color,
    offsetPx: MutableFloatState,
    rangePx: Float,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalNavaTokens.current
    Box(Modifier.fillMaxWidth().height(status + collapsed)) {
        Box(Modifier.fillMaxSize().background(barTop))
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = collapsedTitleAlpha(headerCollapseFraction(offsetPx.floatValue, rangePx))
                }
                .background(surface),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(collapsed)
                .align(Alignment.BottomStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            } else {
                Spacer(Modifier.width(tokens.spacing.lg))
            }
            Text(
                text = title,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        alpha = collapsedTitleAlpha(headerCollapseFraction(offsetPx.floatValue, rangePx))
                    }
                    .semantics { heading() },
                style = tokens.type.title.copy(textDirection = TextDirection.Content),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            actions()
        }
    }
}

@Composable
private fun ListPageExpanded(
    minHeight: Dp,
    title: String,
    subtitle: String?,
    onHeader: Color,
    gradient: Brush,
    showArt: Boolean,
    albumId: Long?,
    mediaStoreId: Long?,
    offsetPx: MutableFloatState,
    rangePx: Float,
    parallaxPx: Float,
    reduceMotion: Boolean,
    playEnabled: Boolean,
    playDescription: String,
    onPlay: (() -> Unit)?,
    onShuffle: (() -> Unit)?,
    headerExtras: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalNavaTokens.current
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clipToBounds()
            .testTag("list_page_header"),
    ) {
        if (showArt) {
            AlbumArt(
                albumId = albumId,
                mediaStoreId = mediaStoreId,
                contentDescription = null,
                clip = false,
                target = screenArtworkTarget(),
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationY = headerParallaxPx(
                            headerCollapseFraction(offsetPx.floatValue, rangePx),
                            parallaxPx,
                            reduceMotion,
                        )
                    },
            )
        }
        Box(Modifier.matchParentSize().background(gradient))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = tokens.spacing.lg, vertical = tokens.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .graphicsLayer {
                        alpha = expandedTitleAlpha(headerCollapseFraction(offsetPx.floatValue, rangePx))
                    },
            ) {
                Text(
                    text = title,
                    modifier = Modifier.clearAndSetSemantics {},
                    style = tokens.type.headline.copy(textDirection = TextDirection.Content),
                    color = onHeader,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = tokens.type.bodyCompact.copy(textDirection = TextDirection.Content),
                        color = onHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                headerExtras()
            }
            if (onPlay != null && onShuffle != null) {
                RoundPlayShuffle(
                    enabled = playEnabled,
                    playDescription = playDescription,
                    onPlay = onPlay,
                    onShuffle = onShuffle,
                )
            }
        }
    }
}

private class ListHeaderConnection(
    private val listState: LazyListState,
    private val rangePx: Float,
    private val offsetPx: MutableFloatState,
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        offsetPx.floatValue = headerScrollOffsetPx(
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset,
            rangePx,
        )
        return Offset.Zero
    }
}
