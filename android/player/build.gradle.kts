// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

plugins {
    id("nava.android.library")
}

android {
    namespace = "io.github.sirtypeofficial.nava.player.platform"
}

dependencies {
    implementation(projects.shared.player.api)
}
