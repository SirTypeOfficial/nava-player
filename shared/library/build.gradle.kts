// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

plugins {
    id("nava.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.model)
            implementation(projects.shared.dedup)
            implementation(projects.shared.database)
            implementation(projects.shared.telegram.api)
            implementation(projects.shared.local)
        }
    }
}
