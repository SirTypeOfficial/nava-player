// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import io.github.sirtypeofficial.nava.model.CrashReporter
import org.koin.core.module.Module
import org.koin.dsl.module

internal fun crashReporterModule(reporter: CrashReporter): Module = module {
    single<CrashReporter> { reporter }
}
