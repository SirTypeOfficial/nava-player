// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.ui.library.HIGHLIGHT_HOLD_MS
import io.github.sirtypeofficial.nava.ui.library.showJumpToNowPlaying
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PlayingArt(
    val copyId: String? = null,
    val albumId: Long? = null,
    val mediaStoreId: Long? = null,
)

val LocalPlayingArt = staticCompositionLocalOf { PlayingArt() }

@Composable
fun rememberCopyIndex(
    copyId: String?,
    resolve: suspend (String) -> Int?,
    reloadKey: Any? = null,
): Int? {
    var index by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(copyId, reloadKey) {
        index = if (copyId.isNullOrBlank()) null else resolve(copyId)
    }
    return index
}

@Composable
fun rememberHeldHighlight(copyId: String?): String? {
    var held by remember(copyId) { mutableStateOf(copyId?.takeIf { it.isNotBlank() }) }
    LaunchedEffect(copyId) {
        if (copyId.isNullOrBlank()) {
            held = null
            return@LaunchedEffect
        }
        held = copyId
        delay(HIGHLIGHT_HOLD_MS)
        held = null
    }
    return held
}

/** Solid primary wash that fades out. Reduce motion holds the wash, then drops it. */
@Composable
fun Modifier.nowPlayingHighlight(active: Boolean): Modifier {
    val reduced = reducedMotion()
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(active, reduced) {
        if (!active) {
            alpha.snapTo(0f)
            return@LaunchedEffect
        }
        alpha.snapTo(1f)
        if (!reduced) alpha.animateTo(0f, tween(HIGHLIGHT_HOLD_MS.toInt()))
    }
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f * alpha.value)
    return background(tint)
}

@Composable
fun ScrollToCopyEffect(
    listState: LazyListState,
    index: Int?,
    reduced: Boolean,
    itemCount: () -> Int,
) {
    LaunchedEffect(index) {
        val target = index ?: return@LaunchedEffect
        scrollToCopy(listState, target, reduced, itemCount)
    }
}

@Composable
fun JumpToNowPlayingButton(
    listState: LazyListState,
    targetIndex: Int?,
    itemCount: () -> Int,
    modifier: Modifier = Modifier,
) {
    val info = listState.layoutInfo
    val first = info.visibleItemsInfo.firstOrNull()?.index ?: -1
    val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
    if (!showJumpToNowPlaying(targetIndex, first, last)) return
    val art = LocalPlayingArt.current
    val label = stringResource(R.string.action_jump_now_playing)
    val reduced = reducedMotion()
    val scope = rememberCoroutineScope()
    Surface(
        onClick = {
            val index = targetIndex ?: return@Surface
            scope.launch { scrollToCopy(listState, index, reduced, itemCount) }
        },
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .heightIn(min = NavaSpacing.touch)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = NavaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
        ) {
            AlbumArt(
                albumId = art.albumId,
                mediaStoreId = art.mediaStoreId,
                modifier = Modifier.size(32.dp),
                contentDescription = null,
            )
            Icon(Icons.Filled.MusicNote, contentDescription = null)
        }
    }
}

internal suspend fun scrollToCopy(
    listState: LazyListState,
    index: Int,
    reduced: Boolean,
    itemCount: () -> Int,
) {
    var stalled = 0
    while (itemCount() <= index && stalled < 4) {
        val count = itemCount()
        if (count <= 0) return
        listState.scrollToItem(count - 1)
        delay(50)
        if (itemCount() <= count) stalled++ else stalled = 0
    }
    if (index < itemCount()) {
        if (reduced) listState.scrollToItem(index) else listState.animateScrollToItem(index)
    }
}
