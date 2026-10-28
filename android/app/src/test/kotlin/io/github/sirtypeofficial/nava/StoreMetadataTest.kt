// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreMetadataTest {
    @Test
    fun localesMatchAndStayWithinLimits() {
        val root = repoRoot()
        val versionCode = versionCode(File(root, "android/app/build.gradle.kts"))
        val en = File(root, "fastlane/metadata/android/en-US")
        val fa = File(root, "fastlane/metadata/android/fa-IR")
        val enFiles = relativeFiles(en)
        val faFiles = relativeFiles(fa)
        assertEquals(enFiles, faFiles)
        val changelog = "changelogs/$versionCode.txt"
        listOf("title.txt", "short_description.txt", "full_description.txt", changelog).forEach { name ->
            assertTrue(name, enFiles.contains(name))
        }
        val limits = mapOf(
            "title.txt" to 30,
            "short_description.txt" to 80,
            "full_description.txt" to 4000,
            changelog to 500,
        )
        listOf(en, fa).forEach { locale ->
            limits.forEach { (name, max) ->
                assertWithinLimit(File(locale, name), max)
            }
        }
    }

    @Test
    fun fastlaneDoesNotMentionGramMusic() {
        val fastlane = File(repoRoot(), "fastlane")
        assertTrue(fastlane.isDirectory)
        val hits = fastlane.walkTopDown()
            .filter { it.isFile }
            .filter { file -> file.readText().contains("grammusic", ignoreCase = true) }
            .map { it.invariantSeparatorsPath }
            .toList()
        assertTrue(hits.joinToString(), hits.isEmpty())
    }
}

private fun assertWithinLimit(file: File, maxCodePoints: Int) {
    val text = file.readText().replace("\r", "").trim()
    assertTrue("${file.path} is blank", text.isNotEmpty())
    val count = text.codePointCount(0, text.length)
    assertTrue(
        "${file.path} has $count code points; limit is $maxCodePoints",
        count <= maxCodePoints,
    )
}

private fun relativeFiles(dir: File): Set<String> {
    assertTrue(dir.path, dir.isDirectory)
    return dir.walkTopDown()
        .filter { it.isFile }
        .map { it.relativeTo(dir).invariantSeparatorsPath }
        .toSet()
}

private fun versionCode(gradleFile: File): Int {
    val match = Regex("""(?m)^\s*versionCode\s*=\s*(\d+)\s*$""").find(gradleFile.readText())
        ?: error("versionCode not found in ${gradleFile.path}")
    return match.groupValues[1].toInt()
}

private fun repoRoot(): File {
    var dir = File(System.getProperty("user.dir")).absoluteFile
    while (true) {
        if (File(dir, "settings.gradle.kts").isFile) return dir
        dir = dir.parentFile ?: error("settings.gradle.kts not found from ${System.getProperty("user.dir")}")
    }
}
