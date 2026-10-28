// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.ResumeCodec
import io.github.sirtypeofficial.nava.player.ResumeState
import io.github.sirtypeofficial.nava.player.ResumeThrottle
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

const val PLAYBACK_RESUME_FILE_NAME = "playback-resume.txt"

interface ResumeStore {
    fun read(): ResumeState?
    fun write(state: ResumeState?)
}

class FileResumeStore(
    private val file: File,
) : ResumeStore {
    override fun read(): ResumeState? {
        if (!file.isFile) return null
        return ResumeCodec.decode(file.readText())
    }

    override fun write(state: ResumeState?) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val encoded = if (state == null || state.mediaIds.isEmpty()) "" else ResumeCodec.encode(state)
        if (encoded.isEmpty()) {
            if (file.exists()) file.delete()
            return
        }
        val tmp = File(parent, "${file.name}.tmp")
        tmp.writeText(encoded)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded)
            tmp.delete()
        }
    }
}

class PlaybackResume(
    private val controller: AndroidPlayerController,
    private val store: ResumeStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun start() {
        scope.launch {
            val saved = readOrNull()
            if (saved != null && saved.mediaIds.isNotEmpty()) {
                controller.restorePaused(saved.mediaIds.map(::CopyId), saved.index, saved.positionMs)
            }
            var lastWriteMs = 0L
            val ticker = launch {
                while (isActive) {
                    delay(ResumeThrottle.INTERVAL_MS)
                    lastWriteMs = persist(lastWriteMs, pauseOrStop = false)
                }
            }
            try {
                controller.state.collect { state ->
                    if (!state.isPlaying) lastWriteMs = persist(lastWriteMs, pauseOrStop = true)
                }
            } finally {
                ticker.cancel()
            }
        }
    }

    private fun readOrNull(): ResumeState? = try {
        store.read()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun persist(lastWriteMs: Long, pauseOrStop: Boolean): Long {
        val now = clock()
        if (!ResumeThrottle.shouldWrite(lastWriteMs, now, pauseOrStop)) return lastWriteMs
        val state = controller.state.value
        try {
            if (state.queue.isEmpty() || state.currentIndex < 0) {
                store.write(null)
            } else {
                val position = if (pauseOrStop) state.positionMs else controller.polledPosition()
                store.write(
                    ResumeState(
                        mediaIds = state.queue.map { it.copyId.value },
                        index = state.currentIndex,
                        positionMs = position,
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return lastWriteMs
        }
        return now
    }
}
