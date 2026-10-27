// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import java.util.Properties

plugins {
    id("nava.android.app")
}

android {
    namespace = "io.github.sirtypeofficial.nava"
    defaultConfig {
        applicationId = "io.github.sirtypeofficial.nava"
        versionCode = 1
        versionName = "0.1.0"
    }

    val prefill = debugCredentialPrefill()
    buildTypes {
        getByName("debug") {
            buildConfigField("int", "TELEGRAM_API_ID", prefill.apiId.toString())
            buildConfigField("String", "TELEGRAM_API_HASH", javaStringLiteral(prefill.apiHash))
        }
        getByName("release") {
            buildConfigField("int", "TELEGRAM_API_ID", "0")
            buildConfigField("String", "TELEGRAM_API_HASH", "\"\"")
        }
    }
}

dependencies {
    implementation(projects.shared.library)
    implementation(projects.shared.database)
    implementation(projects.shared.settings)
    implementation(projects.shared.ui.designsystem)
    implementation(projects.shared.model)
    implementation(projects.shared.player.api)
    implementation(projects.android.player)
    implementation(projects.android.local)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.koin.core)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}

private data class DebugPrefill(val apiId: Int, val apiHash: String)

/**
 * Same rules as [io.github.sirtypeofficial.nava.credentials.TelegramCredentialParser].
 * Environment values win when non-blank. Missing input becomes `0` and `""`.
 */
private fun debugCredentialPrefill(): DebugPrefill {
    val fileProvider = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText
    val fileText = if (fileProvider.isPresent) fileProvider.get() else null
    val envId = providers.environmentVariable("TELEGRAM_API_ID").orElse("").get()
    val envHash = providers.environmentVariable("TELEGRAM_API_HASH").orElse("").get()
    val props = Properties()
    if (!fileText.isNullOrEmpty()) {
        props.load(fileText.reader())
    }
    val fileId = props.getProperty("telegram.apiId")?.trim().orEmpty()
    val fileHash = props.getProperty("telegram.apiHash")?.trim().orEmpty()
    val idText = envId.trim().ifEmpty { fileId }
    val hashText = envHash.trim().ifEmpty { fileHash }
    return DebugPrefill(apiId = idText.toIntOrNull() ?: 0, apiHash = hashText)
}

private fun javaStringLiteral(value: String): String = buildString(value.length + 2) {
    append('"')
    value.forEach { ch ->
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            else -> append(ch)
        }
    }
    append('"')
}
