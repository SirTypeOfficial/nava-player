// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderRulesTest {
    @Test
    fun stripsInternalRootAndCollapsesMiddleSegments() {
        val path = shortenFolderPath(
            "storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio",
        )
        assertEquals("WhatsApp Audio", path.name)
        assertTrue(path.rootedAtInternalStorage)
        assertEquals(listOf("Android", "media", "com.whatsapp", "WhatsApp", "Media"), path.parents)
        assertEquals(
            "Internal storage/…/WhatsApp/Media",
            collapseParentSegments(path.parents, "Internal storage"),
        )
    }

    @Test
    fun shortInternalPathKeepsTheRootAsTheParentLine() {
        val path = shortenFolderPath("/storage/emulated/0/Download")
        assertEquals("Download", path.name)
        assertEquals("Internal storage", collapseParentSegments(path.parents, "Internal storage"))
    }

    @Test
    fun nonInternalPathCollapsesWithoutAStorageLabel() {
        val path = shortenFolderPath("SD/Music/Artist/Album/Disc")
        assertEquals("Disc", path.name)
        assertFalse(path.rootedAtInternalStorage)
        assertEquals("SD/…/Artist/Album", collapseParentSegments(path.parents, null))
    }

    @Test
    fun excludeWinsOnlyForTheSamePath() {
        val include = setOf("Music", "Music/Live")
        val exclude = setOf("Music/Live")
        assertEquals(FolderInclusion.Included, inclusionOf("Music", include, exclude))
        assertEquals(FolderInclusion.Excluded, inclusionOf("Music/Live", include, exclude))
        assertEquals(FolderInclusion.Default, inclusionOf("Music/Studio", include, exclude))
        assertEquals(FolderInclusion.Excluded, inclusionOf("Music", setOf("Music"), setOf("Music")))
    }

    @Test
    fun cycleAndApplyReplaceTheOtherList() {
        assertEquals(FolderInclusion.Included, cycleFolderInclusion(FolderInclusion.Default))
        assertEquals(FolderInclusion.Excluded, cycleFolderInclusion(FolderInclusion.Included))
        assertEquals(FolderInclusion.Default, cycleFolderInclusion(FolderInclusion.Excluded))

        val included = applyFolderInclusion(LibraryScanFilter(), "Music/Live", FolderInclusion.Included)
        assertEquals(setOf("Music/Live"), included.includeFolders)
        val excluded = applyFolderInclusion(included, "Music/Live", FolderInclusion.Excluded)
        assertEquals(emptySet<String>(), excluded.includeFolders)
        assertEquals(setOf("Music/Live"), excluded.excludeFolders)
        val cleared = applyFolderInclusion(excluded, "Music\\Live", FolderInclusion.Default)
        assertEquals(emptySet<String>(), cleared.includeFolders)
        assertEquals(emptySet<String>(), cleared.excludeFolders)
    }

    @Test
    fun filterMatchesStateAndQuery() {
        assertTrue(
            folderMatches(FolderInclusion.Included, FolderListFilter.Included, "tataloo", "Amir Tataloo", "Music/Amir"),
        )
        assertFalse(
            folderMatches(FolderInclusion.Default, FolderListFilter.Included, "", "Download", "Download"),
        )
        assertFalse(
            folderMatches(FolderInclusion.Excluded, FolderListFilter.All, "jazz", "Download", "Music/Download"),
        )
        assertTrue(
            folderMatches(FolderInclusion.Excluded, FolderListFilter.Excluded, "MUSIC", "Download", "Music/Download"),
        )
    }

    @Test
    fun mergeKeepsDetectedCountsAndAddsManualFolders() {
        val merged = mergeKnownFolders(
            listOf(KnownFolder("storage/emulated/0/Music", 4), KnownFolder("Music", 1)),
            setOf("Telegram/Audio"),
        )
        assertEquals(
            listOf(
                KnownFolder("Music", 1),
                KnownFolder("Telegram/Audio", 0),
                KnownFolder("storage/emulated/0/Music", 4),
            ),
            merged,
        )
        val counts = countFolders(
            listOf(FolderInclusion.Default, FolderInclusion.Included, FolderInclusion.Excluded, FolderInclusion.Included),
        )
        assertEquals(FolderCounts(4, 2, 1), counts)
    }
}
