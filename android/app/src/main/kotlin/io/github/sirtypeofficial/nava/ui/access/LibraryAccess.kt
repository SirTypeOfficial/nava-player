// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.access

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SyncReason
import kotlinx.coroutines.flow.StateFlow

interface DevicePermissions {
    fun audioGranted(): Boolean
}

interface LibraryScanner {
    val scanProgress: StateFlow<ScanProgress>
    suspend fun scan(reason: SyncReason)
}

class AndroidDevicePermissions(
    private val context: Context,
) : DevicePermissions {
    override fun audioGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
}

class MusicSourceScanner(
    private val source: MusicSource,
) : LibraryScanner {
    override val scanProgress: StateFlow<ScanProgress> = source.scanProgress

    override suspend fun scan(reason: SyncReason) {
        source.sync(reason)
    }
}

fun audioPermission(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    Manifest.permission.READ_MEDIA_AUDIO
} else {
    Manifest.permission.READ_EXTERNAL_STORAGE
}

fun playbackPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
} else {
    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
