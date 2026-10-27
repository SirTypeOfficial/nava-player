// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex

@Composable
fun <T> ReorderableLazyList(
    items: List<T>,
    key: (T) -> Any,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    row: @Composable (index: Int, item: T, dragHandle: Modifier) -> Unit,
) {
    val listState = rememberLazyListState()
    val itemsState = rememberUpdatedState(items)
    val keyState = rememberUpdatedState(key)
    val onMoveState = rememberUpdatedState(onMove)
    val haptic = LocalHapticFeedback.current
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    val offsets = remember { mutableStateMapOf<Any, Float>() }
    val heights = remember { mutableStateMapOf<Any, Float>() }
    LazyColumn(
        state = listState,
        modifier = modifier,
        userScrollEnabled = draggingKey == null,
    ) {
        itemsIndexed(items, key = { _, item -> key(item) }, contentType = { _, _ -> "reorder" }) { index, item ->
            val itemKey = key(item)
            val handle = Modifier.pointerInput(itemKey) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        draggingKey = itemKey
                        offsets[itemKey] = 0f
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragEnd = {
                        draggingKey = null
                        offsets[itemKey] = 0f
                    },
                    onDragCancel = {
                        draggingKey = null
                        offsets[itemKey] = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        val current = itemsState.value
                        val from = current.indexOfFirst { keyState.value(it) == itemKey }
                        if (from < 0) return@detectDragGesturesAfterLongPress
                        val height = heights[itemKey] ?: 0f
                        val next = (offsets[itemKey] ?: 0f) + amount.y
                        val step = dragStep(next, height)
                        if (step == 0) {
                            offsets[itemKey] = next
                            return@detectDragGesturesAfterLongPress
                        }
                        val to = reorderTarget(from, from + step, current.size)
                        if (to == null) {
                            val limit = height * 0.45f
                            offsets[itemKey] = if (height <= 0f) next else next.coerceIn(-limit, limit)
                        } else {
                            onMoveState.value(from, to)
                            offsets[itemKey] = next - (to - from) * height
                        }
                    },
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .zIndex(if (draggingKey == itemKey) 1f else 0f)
                    .onSizeChanged { heights[itemKey] = it.height.toFloat() }
                    .graphicsLayer { translationY = offsets[itemKey] ?: 0f },
            ) {
                row(index, item, handle)
            }
        }
    }
}
