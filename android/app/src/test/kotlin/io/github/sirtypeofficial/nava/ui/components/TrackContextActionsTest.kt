// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackContextActionsTest {
    @Test
    fun localRowIncludesShareAndSkipsQueueMoves() {
        val actions = trackContextActions(facts(TrackRowKind.Local))
        assertEquals(
            listOf(
                TrackContextAction.PlayNext,
                TrackContextAction.AddToQueue,
                TrackContextAction.AddToPlaylist,
                TrackContextAction.Favorite,
                TrackContextAction.GoToAlbum,
                TrackContextAction.GoToArtist,
                TrackContextAction.HideFromLibrary,
                TrackContextAction.Share,
                TrackContextAction.FileInfo,
            ),
            actions,
        )
        assertFalse(TrackContextAction.Remove in actions)
        assertFalse(TrackContextAction.GoToFolder in actions)
    }

    @Test
    fun downloadedTelegramCanBeShared() {
        assertTrue(TrackContextAction.Share in trackContextActions(facts(TrackRowKind.TelegramDownloaded)))
    }

    @Test
    fun remoteTelegramHidesShare() {
        val actions = trackContextActions(facts(TrackRowKind.TelegramRemote))
        assertFalse(TrackContextAction.Share in actions)
        assertTrue(TrackContextAction.FileInfo in actions)
        assertTrue(TrackContextAction.HideFromLibrary in actions)
    }

    @Test
    fun queueAddsRemoveAndMove() {
        val actions = trackContextActions(facts(TrackRowKind.Local, fromQueue = true))
        assertEquals(
            listOf(TrackContextAction.Remove, TrackContextAction.MoveUp, TrackContextAction.MoveDown),
            actions.takeLast(3),
        )
        assertFalse(TrackContextAction.MoveUp.enabled(facts(TrackRowKind.Local, fromQueue = true, canMoveUp = false)))
        assertTrue(TrackContextAction.MoveDown.enabled(facts(TrackRowKind.Local, fromQueue = true, canMoveDown = true)))
    }

    @Test
    fun favoriteAndFolderChangeTheMiddleOfTheList() {
        val actions = trackContextActions(
            facts(TrackRowKind.Local, favorite = true, goToFolder = true, hasAlbum = false),
        )
        assertTrue(TrackContextAction.Unfavorite in actions)
        assertFalse(TrackContextAction.Favorite in actions)
        assertFalse(TrackContextAction.GoToAlbum in actions)
        assertEquals(
            TrackContextAction.GoToFolder,
            actions[actions.indexOf(TrackContextAction.GoToArtist) + 1],
        )
    }

    private fun facts(
        kind: TrackRowKind,
        favorite: Boolean = false,
        hasAlbum: Boolean = true,
        hasArtist: Boolean = true,
        goToFolder: Boolean = false,
        fromQueue: Boolean = false,
        canMoveUp: Boolean = true,
        canMoveDown: Boolean = false,
    ) = TrackContextFacts(
        kind = kind,
        favorite = favorite,
        hasAlbum = hasAlbum,
        hasArtist = hasArtist,
        goToFolder = goToFolder,
        fromQueue = fromQueue,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
    )
}
