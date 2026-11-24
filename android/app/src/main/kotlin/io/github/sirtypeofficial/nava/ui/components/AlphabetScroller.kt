// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.verticalArrangement
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset

@Composable
fun AlphabetScroller(
    entries: List<AlphabetEntry>,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (entries.size < 2) return

    val selectedIndex = rememberSaveable { mutableStateOf<Int?>(null) }
    val columnHeight = remember { mutableStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(28.dp)
            .testTag("alphabet_scroller")
            .pointerInput(entries) {
                detectVerticalDragGestures(
                    onDragStart = { change ->
                        val y = change.position.y
                        val letterHeight = if (columnHeight.value > 0f) columnHeight.value / entries.size else return@detectVerticalDragGestures
                        val index = ((y) / letterHeight).toInt().coerceIn(0, entries.lastIndex)
                        selectedIndex.value = index
                        onJump(entries[index].firstIndex)
                    },
                    onDrag = { change, offset ->
                        val y = change.position.y
                        val letterHeight = if (columnHeight.value > 0f) columnHeight.value / entries.size else return@detectVerticalDragGestures
                        val index = ((y) / letterHeight).toInt().coerceIn(0, entries.lastIndex)
                        if (index != selectedIndex.value) {
                            selectedIndex.value = index
                            onJump(entries[index].firstIndex)
                        }
                    },
                    onDragEnd = {
                        selectedIndex.value = null
                    },
                    onDragCancel = {
                        selectedIndex.value = null
                    },
                )
            }
            .onSizeChanged { size -> columnHeight.value = size.height.toFloat() }
            .verticalArrangement(Arrangement.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entries.forEachIndexed { index, entry ->
            val isSelected = selectedIndex.value == index
            Text(
                text = entry.letter,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .testTag("alphabet_${entry.letter}")
                    .clickable { onJump(entry.firstIndex) },
            )
        }
    }
}