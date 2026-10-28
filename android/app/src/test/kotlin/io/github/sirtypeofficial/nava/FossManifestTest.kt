// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FossManifestTest {
    @Test
    fun manifestDeclaresPlaybackPermissionsAndBackupExclusions() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertFalse(manifest.contains("firebase", ignoreCase = true))
        assertFalse(manifest.contains("com.google.android.gms"))
        assertTrue(manifest.contains("android:dataExtractionRules"))
        listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.WAKE_LOCK",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.READ_MEDIA_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
        ).forEach { permission ->
            assertTrue(manifest.contains(permission))
        }
        assertTrue(manifest.contains("android:maxSdkVersion=\"32\""))

        val rules = File("src/main/res/xml/data_extraction_rules.xml").readText()
        assertTrue(rules.contains("no_backup"))
        assertTrue(rules.contains("tdlib"))
        assertTrue(rules.contains("secure"))
        assertTrue(rules.contains("cache/tdlib-files"))
        assertTrue(manifest.contains("android:fullBackupContent"))
        val backup = File("src/main/res/xml/backup_rules.xml").readText()
        assertTrue(backup.contains("tdlib"))
        assertTrue(backup.contains("secure"))
        assertTrue(backup.contains("cache/tdlib-files"))
    }

    @Test
    fun gmsManifestKeepsCrashlyticsOffUntilConsent() {
        val gms = File("src/gms/AndroidManifest.xml").readText()
        val crashlytics = Regex("firebase_crashlytics_collection_enabled\"\\s+android:value=\"false\"")
        assertTrue(crashlytics.containsMatchIn(gms))
        val analyticsOff = Regex("firebase_analytics_collection_deactivated\"\\s+android:value=\"true\"")
        assertTrue(analyticsOff.containsMatchIn(gms))
    }

    @Test
    fun mergedFossDebugManifestHasNoFirebaseWhenPresent() {
        val buildDir = File("build")
        if (!buildDir.exists()) {
            return
        }
        val merged = buildDir.walkTopDown()
            .filter { it.isFile && it.name == "AndroidManifest.xml" && it.path.contains("fossDebug") }
            .toList()
        merged.forEach { file ->
            // Android Auto's car-app descriptor key is a plain manifest string, not Play services.
            val text = file.readText().replace("com.google.android.gms.car.application", "")
            assertFalse(file.path, text.contains("firebase", ignoreCase = true))
            assertFalse(file.path, text.contains("com.google.android.gms"))
        }
    }
}
