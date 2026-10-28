// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold start, Home, Library songs, Search, and Now Playing when a track is already up.
 * Every step is optional so an empty library, a missing label, or a Persian UI still passes.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.text(HOME)), 15_000)
        device.waitForIdle()
        flingDown()
        click(LIBRARY)
        device.wait(Until.hasObject(By.text(SONGS)), 5_000)
        click(SONGS)
        device.waitForIdle()
        flingDown()
        click(SEARCH)
        device.waitForIdle()
        val mini = device.findObject(By.res(MINI_PLAYER))
        if (mini != null) {
            runCatching { mini.click() }
            device.wait(Until.hasObject(By.text(CLOSE_PLAYER)), 5_000)
            device.waitForIdle()
        }
    }

    private companion object {
        const val TARGET_PACKAGE = "io.github.sirtypeofficial.nava"
        const val MINI_PLAYER = "nava-mini-player"
        val HOME: Pattern = Pattern.compile("Home|خانه")
        val LIBRARY: Pattern = Pattern.compile("Library|کتابخانه")
        val SONGS: Pattern = Pattern.compile("Songs|قطعه\u200cها")
        val SEARCH: Pattern = Pattern.compile("Search|جستجو")
        val CLOSE_PLAYER: Pattern = Pattern.compile("Close player|بستن پخش\u200cکننده")
    }
}

private fun MacrobenchmarkScope.click(label: Pattern) {
    val node = device.findObject(By.text(label)) ?: return
    runCatching { node.click() }
    device.waitForIdle()
}

private fun MacrobenchmarkScope.flingDown() {
    for (node in device.findObjects(By.scrollable(true))) {
        runCatching {
            node.setGestureMargin(device.displayWidth / 5)
            node.fling(Direction.DOWN)
        }
    }
    device.waitForIdle()
}
