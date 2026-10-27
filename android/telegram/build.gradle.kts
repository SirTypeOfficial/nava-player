// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

plugins {
    id("nava.android.library")
    id("nava.android.tdlib")
}

android {
    namespace = "io.github.sirtypeofficial.nava.telegram.platform"
}

dependencies {
    api(projects.shared.telegram.api)
    implementation(libs.coroutines.core)
    implementation(libs.koin.core)
    implementation(libs.androidx.annotation)
    testImplementation(libs.junit)
}
