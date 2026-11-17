// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.access

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.SyncReport
import kotlinx.coroutines.flow.StateFlow

interface DevicePermissions {
    fun audioGranted(): Boolean
}

interface LibraryScanner {
    val scanProgress: StateFlow<ScanProgress>
    suspend fun scan(reason: SyncReason): SyncReport
}

class AndroidDevicePermissions(
    private val context: Context,
) : DevicePermissions {
    override fun audioGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
}

class MusicSourceScanner(
    private val source: MusicSource,
    private val awaitColdStart: suspend () -> Unit = {},
) : LibraryScanner {
    override val scanProgress: StateFlow<ScanProgress> = source.scanProgress

    override suspend fun scan(reason: SyncReason): SyncReport {
        if (reason == SyncReason.ColdStart) awaitColdStart()
        return source.sync(reason)
    }
}

fun audioPermission(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    Manifest.permission.READ_MEDIA_AUDIO
} else {
    Manifest.permission.READ_EXTERNAL_STORAGE
}

/** Audio only. Notification permission is requested on the first playback, not with this grant. */
fun playbackPermissions(): Array<String> = arrayOf(audioPermission())

fun notificationPermission(): String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    Manifest.permission.POST_NOTIFICATIONS
} else {
    null
}

enum class AudioAccess { Granted, Denied, PermanentlyDenied }

/** Stored when the user has answered the first music-access request, either way. */
const val AUDIO_PERMISSION_HANDLED: String = "audio_permission_handled"

enum class MusicAccessGate { Onboarding, Banner, Ready }

/**
 * First launch with no grant shows onboarding. After the user has answered,
 * a missing grant is the Home and Library banner. A grant is ready to scan.
 * Notification permission is not part of this gate.
 */
fun musicAccessGate(granted: Boolean, requestHandled: Boolean): MusicAccessGate = when {
    granted -> MusicAccessGate.Ready
    requestHandled -> MusicAccessGate.Banner
    else -> MusicAccessGate.Onboarding
}

/**
 * Before the first request, Android also reports that the rationale should not be shown.
 * That is [Denied], not [PermanentlyDenied]. Permanent denial is only after a request
 * that the system will not show again.
 */
fun audioAccess(granted: Boolean, hasRequested: Boolean, shouldShowRationale: Boolean): AudioAccess {
    if (granted) return AudioAccess.Granted
    if (hasRequested && !shouldShowRationale) return AudioAccess.PermanentlyDenied
    return AudioAccess.Denied
}

/** Granting audio in system Settings, then returning to the app, must start a scan. */
fun scanAfterResume(wasGranted: Boolean, nowGranted: Boolean): Boolean = nowGranted && !wasGranted

fun Context.applicationSettingsIntent(): Intent = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", packageName, null),
)

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
