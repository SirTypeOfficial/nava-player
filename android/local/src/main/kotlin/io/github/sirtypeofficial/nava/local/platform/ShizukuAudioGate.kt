// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.ShizukuAvailability
import io.github.sirtypeofficial.nava.local.availabilityAfterBinderDeath
import io.github.sirtypeofficial.nava.local.isAllowedTelegramDataPath
import io.github.sirtypeofficial.nava.local.shizukuAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/**
 * Process-wide Shizuku state. [install] only pings the binder. It does not list files,
 * so startup is not blocked on a 30 GB tree. A later scan runs when the link comes up.
 */
object ShizukuAudioGate {
    private val state = MutableStateFlow(ShizukuAvailability.NotInstalled)
    val availability: StateFlow<ShizukuAvailability> = state.asStateFlow()

    @Volatile private var appContext: Context? = null
    @Volatile private var client: ShizukuTelegramClient? = null
    private var listening = false

    fun canPlay(): Boolean = state.value == ShizukuAvailability.Connected

    fun install(context: Context, onBecameConnected: () -> Unit, onBinderDead: () -> Unit) {
        val app = context.applicationContext
        appContext = app
        refresh(app)
        if (listening) return
        listening = true
        val received = Shizuku.OnBinderReceivedListener {
            val was = canPlay()
            refresh(app)
            if (!was && canPlay()) onBecameConnected()
        }
        val dead = Shizuku.OnBinderDeadListener {
            state.value = availabilityAfterBinderDeath(state.value)
            client?.markDead()
            onBinderDead()
        }
        val permission = Shizuku.OnRequestPermissionResultListener { _, _ ->
            val was = canPlay()
            refresh(app)
            if (!was && canPlay()) onBecameConnected()
        }
        Shizuku.addBinderReceivedListenerSticky(received)
        Shizuku.addBinderDeadListener(dead)
        Shizuku.addRequestPermissionResultListener(permission)
    }

    fun requestPermission() {
        runCatching { Shizuku.requestPermission(PERMISSION_REQUEST) }
    }

    fun bridge(context: Context): TelegramAudioBridge {
        val existing = client
        if (existing != null) return existing
        return ShizukuTelegramClient(context.applicationContext).also { client = it }
    }

    fun open(path: String): ParcelFileDescriptor? {
        val context = appContext ?: return null
        if (!canPlay() || !isAllowedTelegramDataPath(path)) return null
        // The app process cannot resolve this tree. The shell service canonicalizes again.
        return openTelegramDownload(
            path = path,
            alive = true,
            canonical = { raw -> raw },
            openAllowed = { resolved -> bridge(context).open(resolved) },
        )
    }

    internal fun setReadyForTest(ready: Boolean) {
        state.value = if (ready) ShizukuAvailability.Connected else ShizukuAvailability.NotRunning
    }

    internal fun resetForTest() {
        state.value = ShizukuAvailability.NotInstalled
        client = null
    }

    private fun refresh(context: Context) {
        state.value = runCatching {
            shizukuAvailability(
                sdkInt = Build.VERSION.SDK_INT,
                installed = isPackageInstalled(context, SHIZUKU_PACKAGE),
                binderAlive = Shizuku.pingBinder(),
                preV11 = runCatching { Shizuku.isPreV11() }.getOrDefault(false),
                permissionGranted = runCatching {
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false),
            )
        }.getOrDefault(ShizukuAvailability.NotInstalled)
    }

    private companion object {
        const val SHIZUKU_PACKAGE: String = "moe.shizuku.privileged.api"
        const val PERMISSION_REQUEST: Int = 48
    }
}

internal fun isPackageInstalled(context: Context, packageName: String): Boolean = try {
    context.packageManager.getPackageInfo(packageName, 0)
    true
} catch (_: PackageManager.NameNotFoundException) {
    false
}

internal fun shizukuSourceIfReady(context: Context): List<ExternalAudioSource> {
    if (!ShizukuAudioGate.canPlay()) return emptyList()
    return listOf(ShizukuTelegramSource(ShizukuAudioGate.bridge(context)))
}
