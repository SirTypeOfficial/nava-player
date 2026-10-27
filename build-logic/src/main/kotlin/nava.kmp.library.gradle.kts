// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    android {
        namespace = navaNamespace(project.path)
        compileSdk = 37
        minSdk = 26
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
        withHostTest {
            isIncludeAndroidResources = false
        }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

private fun navaNamespace(path: String): String = when (path) {
    ":shared:model" -> "io.github.sirtypeofficial.nava.model"
    ":shared:database" -> "io.github.sirtypeofficial.nava.database"
    ":shared:settings" -> "io.github.sirtypeofficial.nava.settings"
    ":shared:dedup" -> "io.github.sirtypeofficial.nava.dedup"
    ":shared:library" -> "io.github.sirtypeofficial.nava.library"
    ":shared:player:api" -> "io.github.sirtypeofficial.nava.player"
    ":shared:local" -> "io.github.sirtypeofficial.nava.local"
    ":shared:telegram:api" -> "io.github.sirtypeofficial.nava.telegram"
    ":shared:ui:designsystem" -> "io.github.sirtypeofficial.nava.designsystem"
    else -> error("No Nava namespace mapped for $path")
}
