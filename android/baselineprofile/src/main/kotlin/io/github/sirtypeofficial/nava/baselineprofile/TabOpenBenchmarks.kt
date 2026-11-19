// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TabOpenBenchmarks {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun openSearch() = measureTab(SEARCH)

    @Test
    fun openLibrary() = measureTab(LIBRARY)

    @Test
    fun openSettings() = measureTab(SETTINGS)

    @Test
    fun scrollFolders() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable),
        startupMode = StartupMode.WARM,
        iterations = 5,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.waitForIdle()
            val libraryNode = device.findObject(By.text(LIBRARY)) ?: device.findObject(By.desc(LIBRARY))
            if (libraryNode != null) {
                runCatching { libraryNode.click() }
                device.waitForIdle()
                val foldersNode = device.findObject(By.text(FOLDERS)) ?: device.findObject(By.desc(FOLDERS))
                if (foldersNode != null) {
                    runCatching { foldersNode.click() }
                    device.waitForIdle()
                }
            }
        },
    ) {
        var count = 0
        for (scrollable in device.findObjects(By.scrollable(true))) {
            if (count >= 3) break
            runCatching {
                scrollable.setGestureMargin(device.displayWidth / 5)
                if (count < 2) {
                    scrollable.fling(Direction.DOWN)
                } else {
                    scrollable.fling(Direction.UP)
                }
            }
            device.waitForIdle()
            count++
        }
    }

    private fun measureTab(tab: Pattern) {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable),
            startupMode = StartupMode.WARM,
            iterations = 5,
            setupBlock = { pressHome(); startActivityAndWait(); device.waitForIdle() },
        ) {
            val node = device.findObject(By.text(tab)) ?: device.findObject(By.desc(tab))
            if (node != null) {
                runCatching { node.click() }
                device.waitForIdle()
            }
        }
    }

    private companion object {
        const val TARGET_PACKAGE = "io.github.sirtypeofficial.nava"
        val SEARCH: Pattern = Pattern.compile("Search|جستجو")
        val LIBRARY: Pattern = Pattern.compile("Library|کتابخانه")
        val SETTINGS: Pattern = Pattern.compile("Settings|\u062A\u0646\u0638\u06CC\u0645\u0627\u062A")
        val FOLDERS: Pattern = Pattern.compile("Folders|\u067E\u0648\u0634\u0647\u200C\u0647\u0627")
    }
}