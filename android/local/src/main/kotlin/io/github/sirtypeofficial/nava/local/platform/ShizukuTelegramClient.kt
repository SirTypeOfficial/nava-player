// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.os.DeadObjectException
import android.os.IBinder
import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.AudioCandidateRecord
import io.github.sirtypeofficial.nava.local.telegramDataRoots
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku

/**
 * Binds Nava's user service inside Shizuku. Listing and opening happen on the caller's
 * thread, which the library scan keeps off the main thread.
 */
class ShizukuTelegramClient(private val context: Context) : TelegramAudioBridge {
    private val lock = Any()
    private val bindLock = Any()
    private var service: ITelegramDataService? = null
    private var dead = false

    override val alive: Boolean
        get() = !dead && ShizukuAudioGate.canPlay()

    fun markDead() {
        synchronized(lock) {
            dead = true
            service = null
        }
    }

    override fun list(roots: List<String>, sinceMillis: Long, offset: Int, limit: Int): List<AudioCandidateRecord> {
        val remote = requireService()
        val paths = if (roots.isEmpty()) telegramDataRoots() else roots
        return remote.listAudioCandidates(ArrayList(paths), sinceMillis, offset, limit).map { row ->
            AudioCandidateRecord(row.path, row.sizeBytes, row.lastModifiedMs)
        }
    }

    override fun open(path: String): ParcelFileDescriptor {
        val remote = requireService()
        return remote.openFile(path) ?: throw DeadObjectException()
    }

    private fun requireService(): ITelegramDataService {
        if (!ShizukuAudioGate.canPlay()) throw DeadObjectException()
        synchronized(lock) {
            val current = service
            if (!dead && current != null && current.asBinder().isBinderAlive) return current
        }
        return bind()
    }

    private fun bind(): ITelegramDataService {
        synchronized(bindLock) {
            synchronized(lock) {
                val current = service
                if (!dead && current != null && current.asBinder().isBinderAlive) return current
            }
            val latch = CountDownLatch(1)
            var bound: ITelegramDataService? = null
            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    bound = ITelegramDataService.Stub.asInterface(binder)
                    latch.countDown()
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    markDead()
                    latch.countDown()
                }
            }
            val args = Shizuku.UserServiceArgs(
                ComponentName(context.packageName, TelegramDataUserService::class.java.name),
            )
                .daemon(false)
                .processNameSuffix("telegram")
                .debuggable(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
                .version(SERVICE_VERSION)
            Shizuku.bindUserService(args, connection)
            if (!latch.await(BIND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                markDead()
                throw DeadObjectException()
            }
            val ready = bound
            if (ready == null) {
                markDead()
                throw DeadObjectException()
            }
            synchronized(lock) {
                dead = false
                service = ready
            }
            return ready
        }
    }

    private companion object {
        const val SERVICE_VERSION: Int = 2
        const val BIND_TIMEOUT_SECONDS: Long = 8
    }
}
