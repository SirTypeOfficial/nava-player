// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "nava"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(
    ":shared:model",
    ":shared:database",
    ":shared:settings",
    ":shared:dedup",
    ":shared:library",
    ":shared:player:api",
    ":shared:local",
    ":shared:telegram:api",
    ":shared:ui:designsystem",
    ":android:player",
    ":android:local",
    ":android:telegram",
    ":android:app",
    ":android:baselineprofile",
)
