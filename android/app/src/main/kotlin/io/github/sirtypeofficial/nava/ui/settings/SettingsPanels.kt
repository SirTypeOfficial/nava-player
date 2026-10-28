// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.player.platform.EqualizerSupport
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.MinTrackDuration
import io.github.sirtypeofficial.nava.settings.ReplayGainMode

private const val SOURCE_URL = "https://github.com/SirTypeOfficial/nava-player"

@Composable
internal fun AudioSettingsSection(
    audio: AudioSettings,
    equalizer: EqualizerUi,
    onReplayGain: (ReplayGainMode) -> Unit,
    onNormalizeUntagged: (Boolean) -> Unit,
    onPreamp: (Float) -> Unit,
    onPreventClipping: (Boolean) -> Unit,
    onEqualizerEnabled: (Boolean) -> Unit,
    onEqualizerPreset: (Int) -> Unit,
    onEqualizerBand: (Int, Int) -> Unit,
    onSkipSilence: (Boolean) -> Unit,
    onSpeed: (Float) -> Unit,
    onPitch: (Float) -> Unit,
    onCrossfade: (Int) -> Unit,
) {
    SectionTitle(stringResource(R.string.settings_audio))
    val gainOff = stringResource(R.string.settings_rg_off)
    val gainTrack = stringResource(R.string.settings_rg_track)
    val gainAlbum = stringResource(R.string.settings_rg_album)
    val gainLabel = when (audio.replayGain) {
        ReplayGainMode.Off -> gainOff
        ReplayGainMode.Track -> gainTrack
        ReplayGainMode.Album -> gainAlbum
    }
    ChoiceRow(
        title = stringResource(R.string.settings_replay_gain),
        valueLabel = gainLabel,
        options = listOf(
            ReplayGainMode.Off to gainOff,
            ReplayGainMode.Track to gainTrack,
            ReplayGainMode.Album to gainAlbum,
        ),
        selected = audio.replayGain,
        onSelect = onReplayGain,
    )
    Text(
        text = stringResource(R.string.settings_replay_gain_body),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(R.string.settings_rg_gap),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SettingSwitch(
        title = stringResource(R.string.settings_normalize_untagged),
        body = stringResource(R.string.settings_normalize_untagged_body),
        checked = audio.normalizeUntagged,
        onCheckedChange = onNormalizeUntagged,
        enabled = audio.replayGain != ReplayGainMode.Off,
    )
    val preampCd = stringResource(R.string.settings_preamp_cd, audio.preampDb)
    LabeledSlider(
        title = stringResource(R.string.settings_preamp),
        value = audio.preampDb,
        range = -6f..6f,
        steps = 23,
        description = preampCd,
        onChange = onPreamp,
    )
    SettingSwitch(
        title = stringResource(R.string.settings_prevent_clipping),
        body = stringResource(R.string.settings_prevent_clipping_body),
        checked = audio.preventClipping,
        onCheckedChange = onPreventClipping,
    )
    val equalizerReady = equalizer.support != EqualizerSupport.Missing
    SettingSwitch(
        title = stringResource(R.string.settings_equalizer),
        body = stringResource(
            if (equalizer.support == EqualizerSupport.Missing) {
                R.string.settings_equalizer_unsupported
            } else {
                R.string.settings_equalizer_body
            },
        ),
        checked = audio.equalizerEnabled && equalizerReady,
        onCheckedChange = onEqualizerEnabled,
        enabled = equalizerReady,
    )
    if (equalizer.support == EqualizerSupport.Unknown && equalizer.presets.isEmpty() && equalizer.bandCount == 0) {
        Text(
            text = stringResource(R.string.settings_equalizer_waiting),
            modifier = Modifier.padding(horizontal = NavaSpacing.lg),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else if (equalizer.presets.isNotEmpty()) {
        val presetLabel = equalizer.presets.getOrNull(audio.equalizerPreset)
            ?: stringResource(R.string.settings_none)
        ChoiceRow(
            title = stringResource(R.string.settings_eq_preset),
            valueLabel = presetLabel,
            options = equalizer.presets.mapIndexed { index, name -> index to name },
            selected = audio.equalizerPreset,
            onSelect = onEqualizerPreset,
        )
    }
    for (index in 0 until equalizer.bandCount) {
        val level = audio.equalizerBands.getOrElse(index) { 0 }
        val bandCd = stringResource(R.string.settings_eq_band_cd, index + 1, level)
        LabeledSlider(
            title = stringResource(R.string.settings_eq_band, index + 1),
            value = level.toFloat(),
            range = equalizer.levelMin.toFloat()..equalizer.levelMax.toFloat(),
            steps = 0,
            description = bandCd,
            onChange = { onEqualizerBand(index, it.toInt()) },
        )
    }
    SettingSwitch(
        title = stringResource(R.string.settings_skip_silence),
        body = stringResource(R.string.settings_skip_silence_body),
        checked = audio.skipSilence,
        onCheckedChange = onSkipSilence,
    )
    val speedCd = stringResource(R.string.settings_speed_cd, audio.speed)
    LabeledSlider(
        title = stringResource(R.string.settings_speed),
        value = audio.speed,
        range = 0.5f..2f,
        steps = 29,
        description = speedCd,
        onChange = onSpeed,
    )
    val pitchCd = stringResource(R.string.settings_pitch_cd, audio.pitch)
    LabeledSlider(
        title = stringResource(R.string.settings_pitch),
        value = audio.pitch,
        range = 0.5f..2f,
        steps = 29,
        description = pitchCd,
        onChange = onPitch,
    )
    Text(
        text = stringResource(R.string.settings_crossfade_body),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val crossfadeCd = if (audio.crossfadeSeconds == 0) {
        stringResource(R.string.settings_crossfade_off_cd)
    } else {
        stringResource(R.string.settings_crossfade_cd, audio.crossfadeSeconds)
    }
    LabeledSlider(
        title = stringResource(R.string.settings_crossfade),
        value = audio.crossfadeSeconds.toFloat(),
        range = 0f..12f,
        steps = 11,
        description = crossfadeCd,
        onChange = { onCrossfade(kotlin.math.round(it).toInt()) },
    )
}

@Composable
internal fun LibraryScanSection(
    scan: LibraryScanFilter,
    knownFolders: List<String>,
    onMinDuration: (MinTrackDuration) -> Unit,
    onAddInclude: (String) -> Unit,
    onRemoveInclude: (String) -> Unit,
    onAddExclude: (String) -> Unit,
    onRemoveExclude: (String) -> Unit,
    onPickInclude: () -> Unit,
    onPickExclude: () -> Unit,
) {
    val minOff = stringResource(R.string.settings_min_off)
    val min10 = stringResource(R.string.settings_min_10)
    val min30 = stringResource(R.string.settings_min_30)
    val min60 = stringResource(R.string.settings_min_60)
    val durationLabel = when (scan.minDuration) {
        MinTrackDuration.Off -> minOff
        MinTrackDuration.Sec10 -> min10
        MinTrackDuration.Sec30 -> min30
        MinTrackDuration.Sec60 -> min60
    }
    ChoiceRow(
        title = stringResource(R.string.settings_min_duration),
        valueLabel = durationLabel,
        options = listOf(
            MinTrackDuration.Off to minOff,
            MinTrackDuration.Sec10 to min10,
            MinTrackDuration.Sec30 to min30,
            MinTrackDuration.Sec60 to min60,
        ),
        selected = scan.minDuration,
        onSelect = onMinDuration,
    )
    Text(
        text = stringResource(R.string.settings_folders_include_body),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FolderBlock(
        title = stringResource(R.string.settings_folders_include),
        folders = scan.includeFolders.sorted(),
        pickLabel = stringResource(R.string.settings_pick_include),
        onPick = onPickInclude,
        onRemove = onRemoveInclude,
    )
    Text(
        text = stringResource(R.string.settings_folders_exclude_body),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FolderBlock(
        title = stringResource(R.string.settings_folders_exclude),
        folders = scan.excludeFolders.sorted(),
        pickLabel = stringResource(R.string.settings_pick_exclude),
        onPick = onPickExclude,
        onRemove = onRemoveExclude,
    )
    val includeCd = stringResource(R.string.settings_pick_include)
    val excludeCd = stringResource(R.string.settings_pick_exclude)
    val includeLabel = stringResource(R.string.settings_folders_include)
    val excludeLabel = stringResource(R.string.settings_folders_exclude)
    val extras = knownFolders.filter { it !in scan.includeFolders && it !in scan.excludeFolders }
    for (folder in extras) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NavaSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = folder, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { onAddInclude(folder) }, modifier = Modifier.semantics { contentDescription = includeCd }) {
                Text(includeLabel)
            }
            TextButton(onClick = { onAddExclude(folder) }, modifier = Modifier.semantics { contentDescription = excludeCd }) {
                Text(excludeLabel)
            }
        }
    }
}

@Composable
internal fun PlaybackExtraSection(
    pauseOnNoisy: Boolean,
    onPauseOnNoisy: (Boolean) -> Unit,
) {
    SettingSwitch(
        title = stringResource(R.string.settings_pause_noisy),
        body = stringResource(R.string.settings_pause_noisy_body),
        checked = pauseOnNoisy,
        onCheckedChange = onPauseOnNoisy,
    )
    Text(
        text = stringResource(R.string.settings_gapless_note),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun PrivacyExtraSection(
    onClearSearch: () -> Unit,
    onClearPlays: () -> Unit,
) {
    ConfirmAction(
        title = stringResource(R.string.settings_clear_search),
        body = stringResource(R.string.settings_clear_search_body),
        onConfirm = onClearSearch,
    )
    ConfirmAction(
        title = stringResource(R.string.settings_clear_plays),
        body = stringResource(R.string.settings_clear_plays_body),
        onConfirm = onClearPlays,
    )
}

@Composable
internal fun AboutSection(versionName: String) {
    SectionTitle(stringResource(R.string.settings_about))
    val version = stringResource(R.string.settings_version, versionName)
    Text(
        text = version,
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = stringResource(R.string.settings_license),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = stringResource(R.string.settings_credit),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.bodyMedium,
    )
    val uriHandler = LocalUriHandler.current
    val sourceCd = stringResource(R.string.settings_source)
    Text(
        text = stringResource(R.string.settings_source),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button) { uriHandler.openUri(SOURCE_URL) }
            .semantics { contentDescription = sourceCd }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    var privacy by remember { mutableStateOf(false) }
    val privacyLabel = stringResource(R.string.settings_privacy_policy)
    Text(
        text = privacyLabel,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button) { privacy = true }
            .semantics { contentDescription = privacyLabel }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    val privacyWeb = stringResource(R.string.settings_privacy_policy_web)
    Text(
        text = privacyWeb,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button) { uriHandler.openUri(PrivacyPolicy.URL) }
            .semantics { contentDescription = privacyWeb }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    if (privacy) {
        AlertDialog(
            onDismissRequest = { privacy = false },
            title = { Text(privacyLabel) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(stringResource(R.string.settings_privacy_policy_body))
                }
            },
            confirmButton = {
                TextButton(onClick = { privacy = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    var licences by remember { mutableStateOf(false) }
    val oss = stringResource(R.string.settings_oss)
    Text(
        text = oss,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button) { licences = true }
            .semantics { contentDescription = oss }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (licences) {
        AlertDialog(
            onDismissRequest = { licences = false },
            title = { Text(stringResource(R.string.settings_oss)) },
            text = { Text(stringResource(R.string.settings_oss_body)) },
            confirmButton = {
                TextButton(onClick = { licences = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun FolderBlock(
    title: String,
    folders: List<String>,
    pickLabel: String,
    onPick: () -> Unit,
    onRemove: (String) -> Unit,
) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.titleSmall,
    )
    TextButton(
        onClick = onPick,
        modifier = Modifier
            .padding(horizontal = NavaSpacing.sm)
            .semantics { contentDescription = pickLabel },
    ) {
        Text(pickLabel)
    }
    val deleteLabel = stringResource(R.string.action_delete)
    for (folder in folders) {
        FolderRemoveRow(folder = folder, deleteLabel = deleteLabel, onRemove = onRemove)
    }
}

@Composable
private fun FolderRemoveRow(
    folder: String,
    deleteLabel: String,
    onRemove: (String) -> Unit,
) {
    val removeCd = stringResource(R.string.settings_remove_folder, folder)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = folder, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { onRemove(folder) }, modifier = Modifier.semantics { contentDescription = removeCd }) {
            Text(deleteLabel)
        }
    }
}

@Composable
private fun ConfirmAction(
    title: String,
    body: String,
    onConfirm: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button) { open = true }
            .semantics { contentDescription = title }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(text = body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = {
                    open = false
                    onConfirm()
                }) { Text(stringResource(R.string.settings_clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    valueLabel: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.settings_choice_cd, title, valueLabel)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button) { open = true }
            .semantics { contentDescription = description }
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(text = valueLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column {
                    options.forEach { (option, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = NavaSpacing.touch)
                                .clickable {
                                    onSelect(option)
                                    open = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = option == selected,
                                onClick = {
                                    onSelect(option)
                                    open = false
                                },
                            )
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun LabeledSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    description: String,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs)) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.semantics {
                contentDescription = description
                stateDescription = description
            },
        )
    }
}

