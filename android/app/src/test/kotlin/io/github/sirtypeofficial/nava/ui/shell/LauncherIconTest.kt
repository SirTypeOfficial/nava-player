// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LauncherIconTest {
    @Test
    fun adaptiveIconsDeclareAMonochromeLayer() {
        val launcher = read("src/main/res/mipmap-anydpi-v26/ic_launcher.xml")
        val round = read("src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml")
        assertTrue(launcher.contains("<monochrome"))
        assertTrue(launcher.contains("@drawable/ic_launcher_monochrome"))
        assertTrue(round.contains("<monochrome"))
        assertTrue(round.contains("@drawable/ic_launcher_foreground"))
        assertTrue(round.contains("@drawable/ic_launcher_background"))
        val manifest = read("src/main/AndroidManifest.xml")
        assertTrue(manifest.contains("android:icon=\"@mipmap/ic_launcher\""))
        assertTrue(manifest.contains("android:roundIcon=\"@mipmap/ic_launcher_round\""))
        assertTrue(manifest.contains("Theme.Nava.Splash"))
    }

    @Test
    fun foregroundFitsTheSafeZoneAndBackgroundIsSolid() {
        val foreground = read("src/main/res/drawable/ic_launcher_foreground.xml")
        assertTrue(foreground.contains("viewportWidth=\"108\""))
        assertTrue(foreground.contains("#38BDF8"))
        assertTrue(foreground.contains("#20C978"))
        assertTrue(foreground.contains("#8B5CF6"))
        val background = read("src/main/res/drawable/ic_launcher_background.xml")
        assertFalse(background.contains("<gradient"))
        val color = read("src/main/res/values/colors.xml")
        assertTrue(color.contains("ic_launcher_background\">#FF101114"))
        val mono = read("src/main/res/drawable/ic_launcher_monochrome.xml")
        assertTrue(mono.contains("#FFFFFFFF"))
        assertFalse(mono.contains("#38BDF8"))
        assertFalse(mono.contains("#20C978"))
        assertFalse(mono.contains("fillAlpha"))
    }

    private fun read(path: String): String {
        val file = listOf(File(path), File("android/app/$path")).firstOrNull { it.isFile }
            ?: error("missing $path from ${File(".").absolutePath}")
        return file.readText()
    }
}
