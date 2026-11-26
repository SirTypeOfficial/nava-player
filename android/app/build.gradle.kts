// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import com.android.build.api.variant.FilterConfiguration
import java.util.Properties

plugins {
    id("nava.android.app")
    id("nava.android.firebase")
    alias(libs.plugins.androidx.baselineprofile)
}

// Opt-in per-ABI APKs: -Pnava.abiSplits=true. Presence is the switch, same as -Pnava.allAbis.
val abiSplits = providers.gradleProperty("nava.abiSplits").isPresent

android {
    namespace = "io.github.sirtypeofficial.nava"
    defaultConfig {
        applicationId = "io.github.sirtypeofficial.nava"
        versionCode = 14
        versionName = "0.8.5"
    }

    testOptions.unitTests.isIncludeAndroidResources = true

    val releaseSigning = releaseSigningProperties()
    signingConfigs {
        if (releaseSigning != null) {
            create("release") {
                storeFile = file(releaseSigning.getProperty("storeFile"))
                storePassword = releaseSigning.getProperty("storePassword")
                keyAlias = releaseSigning.getProperty("keyAlias")
                keyPassword = releaseSigning.getProperty("keyPassword")
            }
        }
    }

    val buildKeys = telegramBuildProperties()
    val prefill = debugCredentialPrefill(buildKeys)
    val releaseKeys = buildKeys ?: TelegramKeys(0, "")
    buildTypes {
        getByName("debug") {
            buildConfigField("int", "TELEGRAM_API_ID", prefill.apiId.toString())
            buildConfigField("String", "TELEGRAM_API_HASH", javaStringLiteral(prefill.apiHash))
        }
        getByName("release") {
            // R8 full mode is the AGP 8+ default. android.enableR8.fullMode is not set to false.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Phones in the target audience are arm64; pass -Pnava.allAbis=true for a universal build.
            // ndk.abiFilters conflict with ABI splits, so the opt-in split build skips the filter.
            if (!abiSplits && !providers.gradleProperty("nava.allAbis").isPresent) {
                ndk { abiFilters += "arm64-v8a" }
            }
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Release reads only the out-of-repo telegram.properties, never env or local.properties.
            buildConfigField("int", "TELEGRAM_API_ID", releaseKeys.apiId.toString())
            buildConfigField("String", "TELEGRAM_API_HASH", javaStringLiteral(releaseKeys.apiHash))
        }
    }

    if (abiSplits) {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
                isUniversalApk = true
            }
        }
    }
}

if (abiSplits) {
    androidComponents {
        onVariants { variant ->
            variant.outputs.forEach { output ->
                val abi = output.filters
                    .firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                    ?.identifier
                    ?: "universal"
                // Every split keeps versionCode 14. AGP installs one APK without distinct codes.
                // Distinct codes are a Play multi-APK rule. Code 14 updates 0.8.4 (code 13) and
                // any of these APKs can replace another 0.8.5 APK. A higher per-ABI code would
                // block a later install of the universal APK at 14.
                val flavor = variant.flavorName?.takeIf { it.isNotEmpty() } ?: "app"
                output.outputFileName.set("nava-$flavor-$abi-${variant.buildType}.apk")
            }
        }
    }
}

// Generation is a separate device task. assemble* and unit tests must not wait on it.
baselineProfile {
    automaticGenerationDuringBuild = false
    saveInSrc = true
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
    implementation(projects.android.telegram)
    // Manifest class rikka.shizuku.ShizukuProvider is in this artifact.
    implementation(libs.shizuku.provider)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.koin.core)
    implementation(libs.coil.compose)
    // QR images only. Apache-2.0, not a Google Play or Firebase library.
    implementation(libs.zxing.core)
    implementation(libs.androidx.palette)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)
    implementation(libs.paging.common)
    implementation(libs.paging.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(projects.android.baselineprofile)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.media3.session)
    implementation(libs.datastore.preferences.core)
    "gmsImplementation"(platform(libs.firebase.bom))
    "gmsImplementation"(libs.firebase.crashlytics)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.paging.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.navigation.testing)
    // Hosts ComponentActivity for Robolectric Compose tests; debug builds only.
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Forbidden group prefixes: Firebase, Play services, Play, and ML Kit.
// Allowed even under com.google: guava, code.findbugs, errorprone, j2objc,
// and com.google.android.material. Those groups do not match the prefixes.
val fossRuntimeModuleCoordinates =
    provider { configurations.getByName("fossReleaseRuntimeClasspath") }.flatMap { configuration ->
        configuration.incoming.resolutionResult.rootComponent.map { root ->
            val coordinates = linkedSetOf<String>()
            val seen = mutableSetOf<String>()
            val pending = ArrayDeque<org.gradle.api.artifacts.result.ResolvedComponentResult>()
            pending.add(root)
            while (true) {
                val component = pending.removeFirstOrNull() ?: break
                if (!seen.add(component.id.displayName)) {
                    continue
                }
                val identifier = component.id
                if (identifier is org.gradle.api.artifacts.component.ModuleComponentIdentifier) {
                    coordinates.add(identifier.group + ":" + identifier.module)
                }
                component.dependencies.forEach { dependency ->
                    if (dependency is org.gradle.api.artifacts.result.ResolvedDependencyResult) {
                        pending.add(dependency.selected)
                    }
                }
            }
            coordinates.toList()
        }
    }

tasks.register("verifyFossGoogleFree") {
    group = "verification"
    description =
        "Fails if the foss release runtime classpath contains Firebase, Play services, Play, or ML Kit."
    inputs.property("moduleCoordinates", fossRuntimeModuleCoordinates)
    doLast {
        val stored = inputs.properties["moduleCoordinates"]
        val coordinates = when (stored) {
            is List<*> -> stored.map { it.toString() }
            else -> throw org.gradle.api.GradleException(
                "foss runtime module coordinates were not captured",
            )
        }
        val forbidden = listOf(
            "com.google.firebase",
            "com.google.android.gms",
            "com.google.android.play",
            "com.google.mlkit",
        )
        val hits = coordinates.filter { coordinate ->
            val group = coordinate.substringBefore(':')
            forbidden.any { prefix -> group.startsWith(prefix) }
        }
        if (hits.isNotEmpty()) {
            throw org.gradle.api.GradleException(
                "fossReleaseRuntimeClasspath is not Google-free: " + hits.joinToString(", "),
            )
        }
    }
}

tasks.named("check") {
    dependsOn("verifyFossGoogleFree")
}

private data class TelegramKeys(val apiId: Int, val apiHash: String)

/**
 * Build-time Telegram application keys from a properties file outside the repository:
 * the `nava.telegramProperties` Gradle property, else `NAVA_TELEGRAM_PROPERTIES`, else
 * `~/.nava-keys/telegram.properties`. Keys: `TELEGRAM_API_ID` and `TELEGRAM_API_HASH`.
 * Returns null when the file is missing or incomplete; the app then asks at runtime.
 * Values are never logged.
 */
private fun telegramBuildProperties(): TelegramKeys? {
    val path = providers.gradleProperty("nava.telegramProperties")
        .orElse(providers.environmentVariable("NAVA_TELEGRAM_PROPERTIES"))
        .orElse(System.getProperty("user.home") + "/.nava-keys/telegram.properties")
        .get()
    val text = providers.fileContents(rootProject.layout.projectDirectory.file(path)).asText
    if (!text.isPresent) return null
    val props = Properties().apply { load(text.get().reader()) }
    val id = props.getProperty("TELEGRAM_API_ID")?.trim()?.toIntOrNull() ?: 0
    val hash = props.getProperty("TELEGRAM_API_HASH")?.trim().orEmpty()
    return if (id != 0 && hash.isNotEmpty()) TelegramKeys(id, hash) else null
}

/**
 * Debug values: environment variables win, then `local.properties`
 * (`telegram.apiId` / `telegram.apiHash`), then the out-of-repo build keys.
 * Same rules as [io.github.sirtypeofficial.nava.credentials.TelegramCredentialParser].
 * Missing input becomes `0` and `""`.
 */
private fun debugCredentialPrefill(buildKeys: TelegramKeys?): TelegramKeys {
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
    val id = idText.toIntOrNull() ?: 0
    if (id != 0 && hashText.isNotEmpty()) return TelegramKeys(id, hashText)
    return buildKeys ?: TelegramKeys(id, hashText)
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

/**
 * Release signing lives outside the repository. The properties file path comes from the
 * `nava.signingProperties` Gradle property or `NAVA_SIGNING_PROPERTIES`, falling back to
 * `~/.nava-keys/keystore.properties`. Without it the release build is left unsigned.
 */
private fun releaseSigningProperties(): Properties? {
    val path = providers.gradleProperty("nava.signingProperties")
        .orElse(providers.environmentVariable("NAVA_SIGNING_PROPERTIES"))
        .orElse(System.getProperty("user.home") + "/.nava-keys/keystore.properties")
        .get()
    val file = File(path)
    if (!file.isFile) return null
    return Properties().apply { file.reader().use { load(it) } }
}
