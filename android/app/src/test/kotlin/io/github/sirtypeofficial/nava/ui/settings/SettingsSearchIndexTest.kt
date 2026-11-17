// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchIndexTest {
    @Test
    fun englishKeywordFindsReplayGain() {
        val hits = settingsSearchHits("replaygain")
        assertTrue(hits.any { it.id == "replay_gain" })
    }

    @Test
    fun persianTitleFindsPlaybackSettings() {
        val hits = settingsSearchHits("پخش")
        assertTrue(hits.any { it.id == "speed" || it.id == "clear_plays" || it.target is SettingsSearchTarget.Screen })
        assertTrue(hits.any { it.titleEn == "Playback speed" || it.titleFa.contains("پخش") || it.keywordsFa.contains("پخش") || it.id == "next_up" })
    }

    @Test
    fun foldedPersianYehMatchesLike() {
        val arabicYeh = "پسند\u064Aدن"
        val hits = settingsSearchHits(arabicYeh)
        assertEquals("swipe_end", hits.single().id)
    }

    @Test
    fun blankQueryMatchesNothing() {
        assertTrue(settingsSearchHits("   ").isEmpty())
    }

    @Test
    fun catalogReachesEachSettingsSection() {
        val screens = SettingsCatalog.mapNotNull { (it.target as? SettingsSearchTarget.Screen)?.destination }.toSet()
        assertTrue(SettingsDestination.Playback in screens)
        assertTrue(SettingsDestination.Library in screens)
        assertTrue(SettingsDestination.Folders in screens)
        assertTrue(SettingsDestination.Appearance in screens)
        assertTrue(SettingsDestination.Sources in screens)
        assertTrue(SettingsDestination.Privacy in screens)
        assertTrue(SettingsDestination.About in screens)
        assertTrue(SettingsCatalog.any { it.target is SettingsSearchTarget.Telegram })
    }
}
