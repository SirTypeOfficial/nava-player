// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

import java.util.zip.ZipFile
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    id("nava.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.model)
            api(libs.room.runtime)
            api(libs.room.paging)
            api(libs.paging.common)
            implementation(libs.sqlite.bundled)
            implementation(libs.coroutines.core)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(libs.coroutines.test)
        }
    }
}

dependencies {
    add("kspAndroid", libs.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

val sqliteDesktop = configurations.register("sqliteDesktop") {
    isCanBeConsumed = false
    isCanBeResolved = true
    attributes {
        attribute(KotlinPlatformType.attribute, KotlinPlatformType.jvm)
    }
}

dependencies {
    add("sqliteDesktop", libs.sqlite.bundled)
}

val sqliteNative = sqliteNativeCoordinates()

val extractBundledSqliteNative = tasks.register<ExtractBundledSqliteNative>("extractBundledSqliteNative") {
    classpath.from(sqliteDesktop)
    outputDirectory.set(layout.buildDirectory.dir("sqlite-native"))
    nativeEntry.set(sqliteNative.first)
    fileName.set(sqliteNative.second)
}

tasks.withType<Test>().configureEach {
    dependsOn(extractBundledSqliteNative)
    val provider = objects.newInstance(SqliteNativePathProvider::class.java)
    provider.directory.set(layout.buildDirectory.dir("sqlite-native"))
    provider.libraryFileName.set(sqliteNative.second)
    jvmArgumentProviders.add(provider)
}

private fun sqliteNativeCoordinates(): Pair<String, String> {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()
    val archSuffix = when {
        arch.contains("aarch64") || arch == "arm64" -> "arm64"
        arch.contains("64") || arch == "amd64" || arch == "x86_64" -> "x64"
        else -> "x86"
    }
    return when {
        os.contains("win") -> "natives/windows_$archSuffix/sqliteJni.dll" to "sqliteJni.dll"
        os.contains("mac") || os.contains("darwin") ->
            "natives/osx_$archSuffix/libsqliteJni.dylib" to "libsqliteJni.dylib"
        else -> "natives/linux_$archSuffix/libsqliteJni.so" to "libsqliteJni.so"
    }
}

abstract class ExtractBundledSqliteNative : DefaultTask() {
    @get:InputFiles
    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Input
    abstract val nativeEntry: Property<String>

    @get:Input
    abstract val fileName: Property<String>

    @TaskAction
    fun extract() {
        val entryName = nativeEntry.get()
        val jar = classpath.files.firstOrNull { file ->
            file.isFile && ZipFile(file).use { it.getEntry(entryName) != null }
        } ?: error(
            "sqlite-bundled jvm jar has no $entryName. Files: " +
                classpath.files.joinToString { it.name },
        )
        val dest = outputDirectory.get().asFile.resolve(fileName.get())
        dest.parentFile.mkdirs()
        ZipFile(jar).use { zip ->
            zip.getInputStream(zip.getEntry(entryName)).use { input ->
                dest.outputStream().use { input.copyTo(it) }
            }
        }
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
