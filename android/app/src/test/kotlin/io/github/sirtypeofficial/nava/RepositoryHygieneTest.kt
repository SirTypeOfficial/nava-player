// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryHygieneTest {
    @Test
    fun treeHasNoSecretsKeystoresOrNativeLibraries() {
        val root = repoRoot()
        val found = mutableListOf<String>()
        val tracked = trackedFiles(root)
        if (tracked != null) {
            tracked.forEach { relative -> inspect(File(root, relative), relative, found) }
        } else {
            walk(root, root, found)
        }
        assertTrue(found.joinToString("\n"), found.isEmpty())
    }
}

private fun walk(dir: File, root: File, found: MutableList<String>) {
    val children = dir.listFiles() ?: return
    children.forEach { child ->
        if (child.isDirectory) {
            if (child.name !in skipDirs) walk(child, root, found)
            return@forEach
        }
        inspect(child, child.relativeTo(root).invariantSeparatorsPath, found)
    }
}

/** Files git tracks, so gitignored local files (SDK path, TDLib binaries) do not fail the check. */
private fun trackedFiles(root: File): List<String>? = runCatching {
    val process = ProcessBuilder("git", "ls-files", "-z")
        .directory(root)
        .redirectErrorStream(false)
        .start()
    val out = process.inputStream.bufferedReader(Charsets.UTF_8).readText()
    if (process.waitFor() != 0) null else out.split('\u0000').filter { it.isNotEmpty() }
}.getOrNull()

private fun inspect(file: File, relative: String, found: MutableList<String>) {
    if (!file.isFile) return
    if (forbiddenName(file.name)) {
        found += relative
        return
    }
    if (relative.split('/').contains("docs")) return
    if (file.length() > MAX_TEXT_BYTES) return
    val extension = file.extension.lowercase()
    if (extension.isNotEmpty() && extension !in textExtensions) return
    val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return
    if (hardcodedHash.containsMatchIn(text)) found += "$relative api_hash"
}

private fun forbiddenName(name: String): Boolean {
    val lower = name.lowercase()
    return lower.endsWith(".jks") ||
        lower.endsWith(".keystore") ||
        lower == "local.properties" ||
        lower == "google-services.json" ||
        lower.endsWith(".so") ||
        name == "TdApi.java"
}

private fun repoRoot(): File {
    var dir = File(System.getProperty("user.dir")).absoluteFile
    while (true) {
        if (File(dir, "settings.gradle.kts").isFile) return dir
        dir = dir.parentFile ?: error("settings.gradle.kts not found from ${System.getProperty("user.dir")}")
    }
}

private val skipDirs = setOf("build", ".git", ".gradle")
private val textExtensions = setOf(
    "kt", "kts", "java", "xml", "md", "properties", "txt", "json", "toml",
    "yml", "yaml", "pro", "cfg", "gradle", "gitignore",
)
private val hardcodedHash = Regex("api_hash" + "\\s*=\\s*\"")
private const val MAX_TEXT_BYTES = 256L * 1024L
