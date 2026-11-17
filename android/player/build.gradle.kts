// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

plugins {
    id("nava.android.library")
}

android {
    namespace = "io.github.sirtypeofficial.nava.player.platform"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.shared.player.api)
    implementation(projects.shared.settings)
    implementation(projects.shared.database)
    implementation(projects.shared.library)
    implementation(projects.shared.model)
    implementation(projects.shared.telegram.api)
    implementation(projects.android.local)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.datasource)
    implementation(libs.media3.session)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.guava)
    implementation(libs.koin.core)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.coroutines.test)
}
