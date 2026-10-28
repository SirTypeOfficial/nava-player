// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.player.ArmedSleep
import io.github.sirtypeofficial.nava.player.SleepTimerCodec
import io.github.sirtypeofficial.nava.player.SleepTimerStore
import java.io.File

const val SLEEP_TIMER_FILE_NAME = "sleep-timer.txt"

class FileSleepTimerStore(
    private val file: File,
) : SleepTimerStore {
    override fun read(): ArmedSleep? = synchronized(this) {
        if (!file.isFile) return null
        SleepTimerCodec.decode(file.readText())
    }

    override fun write(armed: ArmedSleep?) = synchronized(this) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val encoded = if (armed == null) "" else SleepTimerCodec.encode(armed)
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
