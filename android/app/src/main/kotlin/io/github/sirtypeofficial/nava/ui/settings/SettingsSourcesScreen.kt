// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.settings

import android.content.Context
import android.content.Intent
import io.github.sirtypeofficial.nava.local.platform.ShizukuAudioGate
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.local.ShizukuAvailability
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.TelegramGrantKind
import io.github.sirtypeofficial.nava.local.showsTelegramGrant
import io.github.sirtypeofficial.nava.settings.relativeFolderFromDocumentId

@Composable
internal fun SourcesSettingsRoute(
    state: SettingsUiState,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onGrantFolder: (String) -> Unit,
) {
    val context = LocalContext.current
    val grants = context.contentResolver.persistedUriPermissions.map { it.uri.toString() }
    val saved = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        keepTree(context, uri)
        uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }?.let(onGrantFolder)
        if (uri != null) onRescan()
    }
    val download = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        keepTree(context, uri)
        uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }?.let(onGrantFolder)
        if (uri != null) onRescan()
    }
    val media = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        keepTree(context, uri)
        uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }?.let(onGrantFolder)
        if (uri != null) onRescan()
    }
    SourcesSettingsScreen(
        savedCount = state.telegramSavedCount,
        scanning = state.scanning,
        musicGranted = holdsDocument(grants, TelegramDownloadLocations.MUSIC_TREE_DOCUMENT_ID),
        downloadGranted = holdsDocument(grants, TelegramDownloadLocations.DOWNLOAD_TREE_DOCUMENT_ID),
        mediaNeedsGrant = showsTelegramGrant(grants, TelegramGrantKind.OtherApps) && state.shizuku != ShizukuAvailability.Connected,
        onBack = onBack,
        onRescan = onRescan,
        onGrantSaved = { saved.launch(treeDocumentUri(TelegramDownloadLocations.MUSIC_TREE_DOCUMENT_ID)) },
        onGrantDownload = { download.launch(treeDocumentUri(TelegramDownloadLocations.DOWNLOAD_TREE_DOCUMENT_ID)) },
        onGrantMedia = { media.launch(treeDocumentUri(TelegramDownloadLocations.OFFICIAL_TREE_DOCUMENT_ID)) },
        shizuku = state.shizuku,
        shizukuSongs = state.shizukuSongs,
        onGetShizuku = { openShizukuSite(context) },
        onGrantShizuku = { ShizukuAudioGate.requestPermission() },
    )
}

@Composable
internal fun SourcesSettingsScreen(
    savedCount: Int,
    scanning: Boolean,
    musicGranted: Boolean,
    downloadGranted: Boolean,
    mediaNeedsGrant: Boolean,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onGrantSaved: () -> Unit,
    onGrantDownload: () -> Unit,
    onGrantMedia: () -> Unit,
    shizuku: ShizukuAvailability,
    shizukuSongs: Int,
    onGetShizuku: () -> Unit,
    onGrantShizuku: () -> Unit,
) {
    SettingsPage(title = stringResource(R.string.settings_sources), onBack = onBack, scanning = scanning) {
        SourceCard(
            anchor = "sources_saved",
            title = stringResource(R.string.sources_saved_title),
            body = stringResource(R.string.sources_saved_body),
            status = stringResource(R.string.sources_saved_status, savedCount),
            grantStatus = stringResource(
                if (musicGranted && downloadGranted) R.string.sources_granted else R.string.sources_needs_grant,
            ),
        ) {
            TextButton(
                onClick = onRescan,
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) { Text(stringResource(R.string.sources_rescan)) }
            if (!musicGranted) {
                TextButton(
                    onClick = onGrantSaved,
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) { Text(stringResource(R.string.sources_grant_saved)) }
            }
            if (!downloadGranted) {
                TextButton(
                    onClick = onGrantDownload,
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) { Text(stringResource(R.string.sources_grant_download)) }
            }
        }
        SourceCard(
            anchor = "sources_media",
            title = stringResource(R.string.sources_media_title),
            body = stringResource(R.string.sources_media_body),
            status = stringResource(if (mediaNeedsGrant) R.string.sources_needs_grant else R.string.sources_granted),
            grantStatus = stringResource(R.string.sources_media_title),
        ) {
            if (mediaNeedsGrant) {
                TextButton(
                    onClick = onGrantMedia,
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) { Text(stringResource(R.string.sources_grant_media)) }
            }
        }
        SourceCard(
            anchor = "sources_shizuku",
            title = stringResource(R.string.sources_shizuku_title),
            body = stringResource(R.string.sources_shizuku_body),
            status = shizukuStatus(shizuku, shizukuSongs),
            grantStatus = stringResource(R.string.sources_shizuku_title),
        ) {
            when (shizuku) {
                ShizukuAvailability.NotInstalled, ShizukuAvailability.NotRunning -> {
                    TextButton(
                        onClick = onGetShizuku,
                        modifier = Modifier
                            .heightIn(min = NavaSpacing.touch)
                            .testTag("shizuku_get"),
                    ) { Text(stringResource(R.string.sources_shizuku_get)) }
                }
                ShizukuAvailability.PermissionNeeded -> {
                    TextButton(
                        onClick = onGrantShizuku,
                        modifier = Modifier
                            .heightIn(min = NavaSpacing.touch)
                            .testTag("shizuku_grant"),
                    ) { Text(stringResource(R.string.sources_shizuku_grant)) }
                }
                ShizukuAvailability.Connected -> {
                    TextButton(
                        onClick = onRescan,
                        modifier = Modifier
                            .heightIn(min = NavaSpacing.touch)
                            .testTag("shizuku_rescan"),
                    ) { Text(stringResource(R.string.sources_rescan)) }
                }
                ShizukuAvailability.NotApplicable -> Unit
            }
        }
    }
}

@Composable
private fun SourceCard(
    title: String,
    body: String,
    status: String,
    grantStatus: String,
    anchor: String? = null,
    actions: @Composable () -> Unit,
) {
    val anchored = if (anchor == null) Modifier else Modifier.settingsAnchor(anchor)
    Card(
        modifier = anchored
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm)
            .semantics { contentDescription = "$title. $status. $grantStatus" },
    ) {
        Column(modifier = Modifier.padding(NavaSpacing.lg)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = NavaSpacing.xs),
            )
            if (status.isNotEmpty()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = NavaSpacing.sm),
                )
            }
            actions()
        }
    }
}

internal fun holdsDocument(grants: Collection<String>, documentId: String): Boolean =
    grants.any { it.contains(documentId) }

internal fun treeDocumentUri(documentId: String): Uri = DocumentsContract.buildDocumentUri(
    "com.android.externalstorage.documents",
    documentId,
)

@Composable
private fun shizukuStatus(state: ShizukuAvailability, songs: Int): String = when (state) {
    ShizukuAvailability.NotApplicable -> stringResource(R.string.sources_shizuku_status_unavailable)
    ShizukuAvailability.NotInstalled -> stringResource(R.string.sources_shizuku_status_not_installed)
    ShizukuAvailability.NotRunning -> stringResource(R.string.sources_shizuku_status_not_running)
    ShizukuAvailability.PermissionNeeded -> stringResource(R.string.sources_shizuku_status_permission)
    ShizukuAvailability.Connected -> stringResource(R.string.sources_shizuku_status_connected, songs)
}

private fun openShizukuSite(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun keepTree(context: Context, uri: Uri?) {
    if (uri == null) return
    runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
