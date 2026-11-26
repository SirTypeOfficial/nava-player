// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.player.SLEEP_PRESET_MINUTES
import io.github.sirtypeofficial.nava.player.SleepTimerMode
import io.github.sirtypeofficial.nava.player.parseSleepMinutes
import io.github.sirtypeofficial.nava.ui.format.formatClock
import kotlinx.coroutines.delay

@Composable
internal fun SleepTimerChip(
    state: NowPlayingUiState,
    onExtend: () -> Unit,
    onCancel: () -> Unit,
) {
    if (state.sleepMode == SleepTimerMode.Off) return
    val endOfTrack = state.sleepMode == SleepTimerMode.EndOfTrack
    val deadline = state.sleepDeadlineEpochMs
    var now by remember(deadline) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(deadline, endOfTrack) {
        if (endOfTrack || deadline == null) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val remaining = if (deadline == null) 0L else (deadline - now).coerceAtLeast(0L)
    val clock = formatClock(remaining)
    val label = if (endOfTrack) stringResource(R.string.sleep_end_of_track) else clock
    val description = if (endOfTrack) {
        stringResource(R.string.cd_sleep_end_of_track)
    } else {
        stringResource(R.string.cd_sleep_remaining, clock)
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = NavaSpacing.md)
                    .clearAndSetSemantics { contentDescription = description },
            )
            TextButton(
                onClick = onExtend,
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) {
                Text(stringResource(R.string.sleep_extend))
            }
            IconButton(onClick = onCancel, modifier = Modifier.size(NavaSpacing.touch)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.sleep_cancel))
            }
        }
    }
}

@Composable
internal fun SleepTimerSheet(
    state: NowPlayingUiState,
    onClose: () -> Unit,
    actions: SleepTimerActions,
) {
    val fadeOn = if (state.sleepMode == SleepTimerMode.Off) state.sleepPreference.fade else state.sleepFade
    var custom by remember(state.sleepPreference.minutes) {
        mutableStateOf(state.sleepPreference.minutes.toString())
    }
    val parsed = parseSleepMinutes(custom)
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NavaSpacing.lg)
                .padding(bottom = NavaSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.sleep_timer_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(NavaSpacing.touch)) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.sleep_timer_close))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
            ) {
                SLEEP_PRESET_MINUTES.forEach { minutes ->
                    val presetLabel = stringResource(R.string.cd_sleep_preset, minutes)
                    FilterChip(
                        selected = !state.sleepPreference.endOfTrack && state.sleepPreference.minutes == minutes,
                        onClick = { actions.startMinutes(minutes) },
                        label = { Text(stringResource(R.string.sleep_preset_minutes, minutes)) },
                        modifier = Modifier
                            .heightIn(min = NavaSpacing.touch)
                            .semantics { contentDescription = presetLabel },
                    )
                }
            }
            val endLabel = stringResource(R.string.sleep_end_of_track)
            FilterChip(
                selected = state.sleepPreference.endOfTrack,
                onClick = actions.startEndOfTrack,
                label = { Text(endLabel) },
                modifier = Modifier
                    .heightIn(min = NavaSpacing.touch)
                    .semantics { contentDescription = endLabel },
            )
            OutlinedTextField(
                value = custom,
                onValueChange = { custom = it.filter { ch -> ch.isDigit() }.take(3) },
                label = { Text(stringResource(R.string.sleep_custom_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = { parsed?.let(actions.startMinutes) },
                enabled = parsed != null,
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) {
                Text(stringResource(R.string.sleep_custom_start))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.sleep_fade), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(R.string.sleep_fade_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val fadeLabel = stringResource(R.string.sleep_fade)
                val fadeState = stringResource(if (fadeOn) R.string.a11y_state_on else R.string.a11y_state_off)
                val haptic = LocalHapticFeedback.current
                Switch(
                    checked = fadeOn,
                    onCheckedChange = { next ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        actions.setFade(next)
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = fadeLabel
                        stateDescription = fadeState
                    },
                )
            }
        }
    }
}
