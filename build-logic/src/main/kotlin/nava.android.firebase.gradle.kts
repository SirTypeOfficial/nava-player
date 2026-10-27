// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import com.android.build.api.dsl.ApplicationExtension
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import com.google.gms.googleservices.GoogleServicesPlugin

/*
 * Firebase Crashlytics for the `gms` flavor only. The `foss` flavor never links Firebase.
 *
 * google-services.json is never committed. At configuration time it is copied from, in order:
 *   1. the `nava.googleServices` Gradle property,
 *   2. the `NAVA_GOOGLE_SERVICES` environment variable,
 *   3. `~/.nava-keys/google-services.json`,
 * into the gitignored `src/gms/google-services.json`. The Google Services and Crashlytics Gradle
 * plugins are applied only when that file exists, so CI and F-Droid builds work without it.
 * Pass `-Pnava.firebase=false` to skip Firebase wiring entirely.
 */

val firebaseDisabled = providers.gradleProperty("nava.firebase").orNull == "false"
val googleServicesTarget: File = layout.projectDirectory.file("src/gms/google-services.json").asFile

if (!firebaseDisabled) {
    val source = File(
        providers.gradleProperty("nava.googleServices")
            .orElse(providers.environmentVariable("NAVA_GOOGLE_SERVICES"))
            .orElse(System.getProperty("user.home") + "/.nava-keys/google-services.json")
            .get(),
    )
    if (source.isFile && source.canonicalFile != googleServicesTarget.canonicalFile) {
        val upToDate = googleServicesTarget.isFile && googleServicesTarget.readBytes().contentEquals(source.readBytes())
        if (!upToDate) {
            googleServicesTarget.parentFile.mkdirs()
            source.copyTo(googleServicesTarget, overwrite = true)
        }
    }
}

val firebaseConfigured = !firebaseDisabled && googleServicesTarget.isFile

if (firebaseConfigured) {
    pluginManager.apply("com.google.gms.google-services")
    pluginManager.apply("com.google.firebase.crashlytics")
    extensions.configure<GoogleServicesPlugin.GoogleServicesPluginConfig> {
        // The file lives in src/gms only; foss variants must not fail for lacking it.
        missingGoogleServicesStrategy = GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
    }
}

extensions.configure<ApplicationExtension> {
    productFlavors {
        getByName("foss") { buildConfigField("boolean", "FIREBASE_CONFIGURED", "false") }
        getByName("gms") { buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseConfigured.toString()) }
    }
    if (firebaseConfigured) {
        // Mapping upload needs network access to Google; opt in with -Pnava.crashlyticsMappingUpload.
        val uploadMapping = providers.gradleProperty("nava.crashlyticsMappingUpload").isPresent
        buildTypes.configureEach {
            (this as ExtensionAware).extensions.configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = uploadMapping
            }
        }
    }
}
