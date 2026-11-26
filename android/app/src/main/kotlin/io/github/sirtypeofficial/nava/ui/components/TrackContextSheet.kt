// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.ui.library.FolderJumpArgument
import io.github.sirtypeofficial.nava.ui.library.goToFolderTarget
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.SourceKind
import kotlinx.coroutines.launch
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.player.shareTrack
import org.koin.core.context.GlobalContext
import java.text.NumberFormat
import java.util.Locale

class TrackContextController {
    private val state = mutableStateOf<TrackContextRequest?>(null)
    val request: TrackContextRequest? get() = state.value

    fun open(value: TrackContextRequest) {
        state.value = value
    }

    fun dismiss() {
        state.value = null
    }
}

class TrackDestinations(
    val openAlbum: (String) -> Unit,
    val openArtist: (String) -> Unit,
    val openFolder: ((FolderJumpArgument) -> Unit)?,
)

val LocalTrackContext = staticCompositionLocalOf<TrackContextController?> { null }
val LocalTrackDestinations = staticCompositionLocalOf<TrackDestinations?> { null }

@Composable
fun rememberTrackOpen(request: TrackContextRequest): () -> Unit {
    val controller = LocalTrackContext.current
    val current = rememberUpdatedState(request)
    val host = rememberUpdatedState(controller)
    return { host.value?.open(current.value) }
}

@Composable
fun TrackMenuButton(onOpen: () -> Unit) {
    IconButton(onClick = onOpen, modifier = Modifier.size(NavaSpacing.touch)) {
        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_song_menu))
    }
}

@Composable
fun TrackContextHost(
    controller: TrackContextController,
    hide: TrackHideViewModel,
    snackbar: SnackbarHostState,
) {
    val request = controller.request
    val pending by hide.pending.collectAsStateWithLifecycle()
    val hiddenMessage = stringResource(R.string.snackbar_hidden)
    val undoLabel = stringResource(R.string.action_undo)
    val context = LocalContext.current
    val destinations = LocalTrackDestinations.current
    val scope = rememberCoroutineScope()
    val folderTarget = request?.let {
        goToFolderTarget(
            copyId = it.copyId,
            remoteOnly = it.facts.kind == TrackRowKind.TelegramRemote,
            folder = it.folder,
        )
    }
    LaunchedEffect(pending) {
        if (pending == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = hiddenMessage,
            actionLabel = undoLabel,
            duration = navaSnackbarDuration(),
        )
        if (result == SnackbarResult.ActionPerformed) hide.undo() else hide.consume()
    }
    if (request != null) {
        val folder = folderTarget != null && destinations?.openFolder != null
        TrackContextSheet(
            request = request,
            goToFolder = folder,
            onDismiss = controller::dismiss,
            onAction = { action ->
                val open = request
                val target = folderTarget
                // Let the dismiss frame draw before repository or player work.
                scope.launch {
                    withFrameNanos { }
                    when (action) {
                        TrackContextAction.PlayNext -> open.onPlayNext()
                        TrackContextAction.AddToQueue -> open.onAddToQueue()
                        TrackContextAction.AddToPlaylist -> open.onAddToPlaylist?.invoke()
                        TrackContextAction.Favorite, TrackContextAction.Unfavorite -> open.onFavorite?.invoke()
                        TrackContextAction.GoToAlbum -> open.albumLibraryId?.let { destinations?.openAlbum?.invoke(it) }
                        TrackContextAction.GoToArtist -> open.artistLibraryId?.let { destinations?.openArtist?.invoke(it) }
                        TrackContextAction.GoToFolder -> {
                            val folder = destinations?.openFolder
                            if (folder != null && target != null) folder(target)
                        }
                        TrackContextAction.HideFromLibrary -> hide.hide(open.copyId, open.mediaStoreId, open.title)
                        TrackContextAction.Share -> context.shareTrack(open.mediaStoreId, open.documentUri, open.filePath)
                        TrackContextAction.FileInfo -> Unit
                        TrackContextAction.Remove -> open.onRemove?.invoke()
                        TrackContextAction.MoveUp -> open.onMoveUp?.invoke()
                        TrackContextAction.MoveDown -> open.onMoveDown?.invoke()
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackContextSheet(
    request: TrackContextRequest,
    goToFolder: Boolean,
    onDismiss: () -> Unit,
    onAction: (TrackContextAction) -> Unit,
) {
    val facts = request.facts.copy(goToFolder = goToFolder)
    val actions = trackContextActions(facts)
    val reduced = reducedMotion()
    val body = @Composable {
        TrackContextBody(request, facts, actions, onDismiss, onAction)
    }
    if (reduced) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.fillMaxSize().clickable(onClick = onDismiss))
                Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    body()
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) { body() }
    }
}

@Composable
private fun TrackContextBody(
    request: TrackContextRequest,
    facts: TrackContextFacts,
    actions: List<TrackContextAction>,
    onDismiss: () -> Unit,
    onAction: (TrackContextAction) -> Unit,
) {
    var info by remember(request.copyId) { mutableStateOf(false) }
    val title = request.title.ifBlank { stringResource(R.string.unknown_title) }
    val artist = request.artist.ifBlank { stringResource(R.string.unknown_artist) }
    val blur = sheetArtworkBlur()
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .semantics { paneTitle = title },
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 96.dp)) {
            ArtworkBlurPlate(
                albumId = request.mediaStoreAlbumId,
                fraction = blur,
                scrim = headerScrim(MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
            ) {
                AlbumArt(
                    albumId = request.mediaStoreAlbumId,
                    modifier = Modifier.size(NavaSpacing.touch),
                    mediaStoreId = request.mediaStoreId,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = isolate(title),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = isolate(artist),
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        actions.forEach { action ->
            val label = actionLabel(action)
            ContextActionRow(
                label = label,
                icon = actionIcon(action),
                enabled = action.enabled(facts),
                onClick = {
                    if (action == TrackContextAction.FileInfo) {
                        info = true
                    } else {
                        onDismiss()
                        onAction(action)
                    }
                },
            )
        }
        request.extras.forEach { extra ->
            ContextActionRow(
                label = extra.label,
                icon = Icons.Filled.MoreVert,
                enabled = extra.enabled,
                onClick = {
                    onDismiss()
                    extra.onClick()
                },
            )
        }
    }
    if (info) {
        FileInfoDialog(request.file, title, onDismiss = { info = false })
    }
}

@Composable
private fun ContextActionRow(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = NavaSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FileInfoDialog(file: TrackFileFacts, title: String, onDismiss: () -> Unit) {
    val unknown = stringResource(R.string.file_info_unknown)
    val format = file.codec.shortName().ifBlank { unknown }
    val bitrate = file.bitrateBps?.let { bps ->
        stringResource(R.string.file_info_kbps, (bps + 500) / 1000)
    } ?: unknown
    val size = file.sizeBytes?.takeIf { it >= 0 }?.let(::formatByteCount) ?: unknown
    val place = file.location.ifBlank { unknown }
    val placeLabel = stringResource(if (file.locationIsChat) R.string.file_info_chat else R.string.file_info_path)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_file_info)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NavaSpacing.sm)) {
                Text(
                    text = isolate(title),
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                InfoLine(stringResource(R.string.file_info_format), format)
                InfoLine(stringResource(R.string.file_info_bitrate), bitrate)
                InfoLine(stringResource(R.string.file_info_size), size)
                InfoLine(placeLabel, place)
                InfoLine(stringResource(R.string.file_info_source), sourceBadge(file.source))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        },
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
    )
}

@Composable
private fun sourceBadge(source: SourceKind): String = when (source) {
    SourceKind.Telegram -> stringResource(R.string.source_telegram)
    SourceKind.TelegramDownloaded -> stringResource(R.string.source_telegram_downloaded)
    SourceKind.MediaStore, SourceKind.Saf -> stringResource(R.string.source_on_device)
}

@Composable
private fun actionLabel(action: TrackContextAction): String = when (action) {
    TrackContextAction.PlayNext -> stringResource(R.string.action_play_next)
    TrackContextAction.AddToQueue -> stringResource(R.string.action_add_to_queue)
    TrackContextAction.AddToPlaylist -> stringResource(R.string.action_add_to_playlist)
    TrackContextAction.Favorite -> stringResource(R.string.action_favorite)
    TrackContextAction.Unfavorite -> stringResource(R.string.action_unfavorite)
    TrackContextAction.GoToAlbum -> stringResource(R.string.action_go_to_album)
    TrackContextAction.GoToArtist -> stringResource(R.string.action_go_to_artist)
    TrackContextAction.GoToFolder -> stringResource(R.string.action_go_to_folder)
    TrackContextAction.HideFromLibrary -> stringResource(R.string.action_hide_from_library)
    TrackContextAction.Share -> stringResource(R.string.action_share)
    TrackContextAction.FileInfo -> stringResource(R.string.action_file_info)
    TrackContextAction.Remove -> stringResource(R.string.queue_remove)
    TrackContextAction.MoveUp -> stringResource(R.string.queue_move_up)
    TrackContextAction.MoveDown -> stringResource(R.string.queue_move_down)
}

private fun actionIcon(action: TrackContextAction): ImageVector = when (action) {
    TrackContextAction.PlayNext -> Icons.Filled.SkipNext
    TrackContextAction.AddToQueue -> Icons.Filled.QueueMusic
    TrackContextAction.AddToPlaylist -> Icons.Filled.PlaylistAdd
    TrackContextAction.Favorite -> Icons.Filled.FavoriteBorder
    TrackContextAction.Unfavorite -> Icons.Filled.Favorite
    TrackContextAction.GoToAlbum -> Icons.Filled.Album
    TrackContextAction.GoToArtist -> Icons.Filled.Person
    TrackContextAction.GoToFolder -> Icons.Filled.Folder
    TrackContextAction.HideFromLibrary -> Icons.Filled.VisibilityOff
    TrackContextAction.Share -> Icons.Filled.Share
    TrackContextAction.FileInfo -> Icons.Filled.Info
    TrackContextAction.Remove -> Icons.Filled.Delete
    TrackContextAction.MoveUp -> Icons.Filled.ArrowUpward
    TrackContextAction.MoveDown -> Icons.Filled.ArrowDownward
}

@Composable
private fun sheetArtworkBlur(): Float {
    val repository = remember {
        runCatching { GlobalContext.get().get<SettingsRepository>() }.getOrNull()
    } ?: return 0.6f
    val blur by repository.artworkBlur.collectAsStateWithLifecycle(0.6f)
    return blur.coerceIn(0f, 1f)
}

internal fun formatByteCount(bytes: Long): String {
    val digits = NumberFormat.getNumberInstance(Locale.getDefault())
    val kb = 1024.0
    val (value, unit) = when {
        bytes < 1024 -> return "${digits.format(bytes)} B"
        bytes < 1024 * 1024 -> bytes / kb to "KB"
        bytes < 1024L * 1024 * 1024 -> bytes / (kb * kb) to "MB"
        else -> bytes / (kb * kb * kb) to "GB"
    }
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return "${digits.format(rounded)} $unit"
}
