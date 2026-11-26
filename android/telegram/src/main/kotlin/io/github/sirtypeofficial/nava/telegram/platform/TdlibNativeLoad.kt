// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

/**
 * True when [call] returns. A missing `libtdjni` surfaces as a [LinkageError]
 * ([UnsatisfiedLinkError], or [ExceptionInInitializerError] / [NoClassDefFoundError]
 * when the class initializer did not swallow it). That is "Telegram unavailable", not a crash.
 * Any other failure still propagates.
 */
internal fun tdlibNativeCallSucceeded(call: () -> Unit): Boolean =
    try {
        call()
        true
    } catch (_: LinkageError) {
        false
    }
