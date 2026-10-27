// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.github.sirtypeofficial.nava.BuildConfig
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.NoopCrashReporter

internal fun createCrashReporter(context: android.content.Context): CrashReporter {
    if (!BuildConfig.FIREBASE_CONFIGURED || FirebaseApp.getApps(context).isEmpty()) {
        return NoopCrashReporter
    }
    return runCatching {
        FirebaseCrashReporter(FirebaseCrashlytics.getInstance())
    }.getOrDefault(NoopCrashReporter)
}

internal class FirebaseCrashReporter(
    private val crashlytics: FirebaseCrashlytics,
) : CrashReporter {
    @Volatile
    private var collectionEnabled: Boolean = false

    override val isAvailable: Boolean = true

    override fun setCollectionEnabled(enabled: Boolean) {
        if (!enabled) {
            collectionEnabled = false
            runCatching { crashlytics.setCrashlyticsCollectionEnabled(false) }
            runCatching { crashlytics.deleteUnsentReports() }
            return
        }
        runCatching {
            crashlytics.setCrashlyticsCollectionEnabled(true)
            collectionEnabled = true
        }
    }

    override fun recordNonFatal(area: ErrorArea, error: Throwable) {
        if (!collectionEnabled) return
        runCatching {
            if (!collectionEnabled) return@runCatching
            crashlytics.setCustomKey("area", area.name)
            crashlytics.recordException(error)
        }
    }

    override fun breadcrumb(message: String) {
        if (!collectionEnabled) return
        runCatching {
            if (!collectionEnabled) return@runCatching
            crashlytics.log(message)
        }
    }
}
