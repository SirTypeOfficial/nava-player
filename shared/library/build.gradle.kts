// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import org.gradle.api.tasks.testing.Test

plugins {
    id("nava.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.model)
            implementation(projects.shared.dedup)
            implementation(projects.shared.database)
            implementation(projects.shared.telegram.api)
            implementation(projects.shared.local)
            implementation(libs.coroutines.core)
            implementation(libs.koin.core)
            implementation(libs.paging.common)
        }
        commonTest.dependencies {
            implementation(libs.coroutines.test)
            implementation(libs.koin.test)
            implementation(libs.paging.testing)
        }
    }
}

tasks.withType<Test>().configureEach {
    val database = project(":shared:database")
    dependsOn(database.tasks.named("extractBundledSqliteNative"))
    val provider = objects.newInstance(SqliteNativePathProvider::class.java)
    provider.directory.set(database.layout.buildDirectory.dir("sqlite-native"))
    provider.libraryFileName.set(sqliteNativeLibraryName())
    jvmArgumentProviders.add(provider)
}

private fun sqliteNativeLibraryName(): String {
    val os = System.getProperty("os.name").lowercase()
    return when {
        os.contains("win") -> "sqliteJni.dll"
        os.contains("mac") || os.contains("darwin") -> "libsqliteJni.dylib"
        else -> "libsqliteJni.so"
    }
}

abstract class SqliteNativePathProvider : CommandLineArgumentProvider {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val directory: DirectoryProperty

    @get:Input
    abstract val libraryFileName: Property<String>

    override fun asArguments(): Iterable<String> {
        val path = directory.get().asFile.absolutePath
        return listOf(
            "-Dandroidx.sqlite.driver.bundled.path=$path",
            "-Dandroidx.sqlite.driver.bundled.name=${libraryFileName.get()}",
        )
    }
}
