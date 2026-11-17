// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.startup

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs [onDrawn] once, on the main thread, after the first activity frame is drawn.
 */
internal fun Application.installFirstFrameHook(onDrawn: () -> Unit) {
    val once = AtomicBoolean(false)
    registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            val content = activity.findViewById<View>(android.R.id.content) ?: return
            content.viewTreeObserver.addOnDrawListener(object : ViewTreeObserver.OnDrawListener {
                private var handled = false

                override fun onDraw() {
                    if (handled) return
                    handled = true
                    content.post {
                        if (content.viewTreeObserver.isAlive) {
                            content.viewTreeObserver.removeOnDrawListener(this)
                        }
                        if (once.compareAndSet(false, true)) onDrawn()
                    }
                }
            })
        }

        override fun onActivityStarted(activity: Activity) = Unit

        override fun onActivityResumed(activity: Activity) = Unit

        override fun onActivityPaused(activity: Activity) = Unit

        override fun onActivityStopped(activity: Activity) = Unit

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

        override fun onActivityDestroyed(activity: Activity) = Unit
    })
}
