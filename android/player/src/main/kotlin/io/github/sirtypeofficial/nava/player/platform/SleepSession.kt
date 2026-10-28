// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.os.Bundle
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.sirtypeofficial.nava.player.SLEEP_ACTION_CANCEL
import io.github.sirtypeofficial.nava.player.SLEEP_ACTION_EXTEND
import io.github.sirtypeofficial.nava.player.SLEEP_ACTION_START
import io.github.sirtypeofficial.nava.player.SLEEP_EXTRA_DEADLINE
import io.github.sirtypeofficial.nava.player.SLEEP_EXTRA_END
import io.github.sirtypeofficial.nava.player.SLEEP_EXTRA_FADE
import io.github.sirtypeofficial.nava.player.SLEEP_EXTRA_MINUTES
import io.github.sirtypeofficial.nava.player.SLEEP_EXTRA_MODE
import io.github.sirtypeofficial.nava.player.SLEEP_EXTRA_REMAINING
import io.github.sirtypeofficial.nava.player.SleepSessionSnapshot
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.applySleepAction
import io.github.sirtypeofficial.nava.player.sleepAction

@OptIn(UnstableApi::class)
internal open class SleepSessionCallback(
    private val ownerPackage: String,
    private val sleep: SleepTimer,
) : MediaLibrarySession.Callback {
    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult = libraryConnection(session, withSleep = true)

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        if (controller.packageName != ownerPackage) {
            return Futures.immediateFuture(SessionResult(SessionError.ERROR_PERMISSION_DENIED))
        }
        val action = sleepAction(customCommand.customAction)
            ?: return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        val ok = applySleepAction(
            action = action,
            timer = sleep,
            minutes = args.getInt(SLEEP_EXTRA_MINUTES),
            endOfTrack = args.getBoolean(SLEEP_EXTRA_END),
            fade = args.getBoolean(SLEEP_EXTRA_FADE),
            mediaId = session.player.currentMediaItem?.mediaId,
        )
        val code = if (ok) SessionResult.RESULT_SUCCESS else SessionError.ERROR_BAD_VALUE
        return Futures.immediateFuture(SessionResult(code))
    }
}

@OptIn(UnstableApi::class)
internal fun libraryConnection(
    session: MediaSession,
    withSleep: Boolean,
): MediaSession.ConnectionResult {
    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
        .apply {
            if (withSleep) {
                add(SessionCommand(SLEEP_ACTION_START, Bundle.EMPTY))
                add(SessionCommand(SLEEP_ACTION_EXTEND, Bundle.EMPTY))
                add(SessionCommand(SLEEP_ACTION_CANCEL, Bundle.EMPTY))
            }
        }
        .build()
    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
        .setAvailableSessionCommands(commands)
        .setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
        .build()
}

internal fun SleepSessionSnapshot.toBundle(): Bundle = Bundle().apply {
    putString(SLEEP_EXTRA_MODE, mode)
    putBoolean(SLEEP_EXTRA_FADE, fade)
    deadlineEpochMs?.let { putLong(SLEEP_EXTRA_DEADLINE, it) }
    remainingMs?.let { putLong(SLEEP_EXTRA_REMAINING, it) }
}
