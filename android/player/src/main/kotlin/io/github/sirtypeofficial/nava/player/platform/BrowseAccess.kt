// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

internal enum class MediaAccess { Owner, Browser, Denied }

internal const val ANDROID_SYSTEM_UID = 1000
internal const val ANDROID_BLUETOOTH_UID = 1002

/**
 * Package names that may browse and control playback.
 * The app package is compared separately and also receives sleep-timer commands.
 * System uid 1000 and bluetooth uid 1002 are allowed so an OEM media template
 * still connects when its package name is not in this set.
 */
internal val AUTO_BROWSER_PACKAGES = setOf(
    "com.android.systemui",
    "com.android.bluetooth",
    "com.google.android.projection.gearhead",
    "com.google.android.googlequicksearchbox",
    "com.google.android.carassistant",
    "com.android.car.media",
    "com.android.car.carlauncher",
    "com.google.android.apps.automotive.templates.host",
)

internal fun mediaCallerAllowed(ownerPackage: String, callerPackage: String, callerUid: Int): MediaAccess {
    if (ownerPackage.isNotEmpty() && callerPackage == ownerPackage) return MediaAccess.Owner
    if (callerUid == ANDROID_SYSTEM_UID || callerUid == ANDROID_BLUETOOTH_UID) return MediaAccess.Browser
    if (callerPackage in AUTO_BROWSER_PACKAGES) return MediaAccess.Browser
    return MediaAccess.Denied
}
