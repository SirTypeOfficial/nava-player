// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import com.android.build.api.dsl.LibraryExtension
import java.io.File
import nava.TdlibMarkerValueSource

/*
 * Official TDLib Java/JNI is an optional external input, same shape as the Firebase json lookup.
 * Order: Gradle property nava.tdlibDir, env NAVA_TDLIB_DIR, then <repo>/../nava-artifacts/tdlib.
 * The lifecycle line names the mode only.
 */

val tdlibDir = providers.gradleProperty("nava.tdlibDir")
    .orElse(providers.environmentVariable("NAVA_TDLIB_DIR"))
    .orElse(rootProject.projectDir.parentFile.resolve("nava-artifacts").resolve("tdlib").absolutePath)

val tdlibAvailable = providers.of(TdlibMarkerValueSource::class.java) {
    parameters.directory.set(tdlibDir)
}.get()

logger.lifecycle(
    if (tdlibAvailable) "Nava TDLib: Java/JNI mode" else "Nava TDLib: stub mode",
)

val resolvedTdlibDir = tdlibDir.get()

extensions.configure<LibraryExtension> {
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
        buildConfigField("boolean", "TDLIB_AVAILABLE", tdlibAvailable.toString())
    }
    sourceSets.named("main") {
        if (tdlibAvailable) {
            java.srcDir(File(resolvedTdlibDir, "java"))
            kotlin.directories += "src/tdlib/kotlin"
            jniLibs.srcDir(File(resolvedTdlibDir, "jniLibs"))
        } else {
            kotlin.directories += "src/notdlib/kotlin"
        }
    }
}
