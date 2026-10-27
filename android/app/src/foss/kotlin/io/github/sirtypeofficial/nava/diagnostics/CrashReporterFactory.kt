// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.NoopCrashReporter

internal fun createCrashReporter(context: android.content.Context): CrashReporter = NoopCrashReporter
