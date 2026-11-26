// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp

@Composable
fun AlphabetScroller(
    entries: List<AlphabetEntry>,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = rememberSaveable { mutableStateOf<Int?>(null) }
    val columnHeight = remember { mutableStateOf(0f) }
    if (entries.size < 2) return

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(28.dp)
            .testTag("alphabet_scroller")
            .pointerInput(entries) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    down.consume()
                    var lastIndex: Int? = null
                    val height = columnHeight.value
                    if (height <= 0f) return@awaitEachGesture
                    var index = alphabetTouchIndex(down.position.y, height, entries.size)
                    lastIndex = index
                    selectedIndex.value = index
                    onJump(entries[index].firstIndex)
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            selectedIndex.value = null
                            break
                        }
                        change.consume()
                        index = alphabetTouchIndex(change.position.y, columnHeight.value, entries.size)
                        if (index != lastIndex) {
                            lastIndex = index
                            selectedIndex.value = index
                            onJump(entries[index].firstIndex)
                        }
                    }
                }
            }
            .onSizeChanged { size -> columnHeight.value = size.height.toFloat() },
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entries.forEachIndexed { index, entry ->
            val isSelected = selectedIndex.value == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("alphabet_${entry.letter}")
                    .clickable { onJump(entry.firstIndex) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.letter,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
