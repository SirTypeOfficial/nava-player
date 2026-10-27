// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

plugins {
    id("nava.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.model)
            implementation(projects.shared.ui.designsystem)
            implementation(libs.datastore.preferences.core)
            implementation(libs.coroutines.core)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(libs.coroutines.test)
        }
    }
}
