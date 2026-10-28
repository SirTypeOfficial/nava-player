// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class StringParityTest {
    @Test
    fun englishAndPersianStringKeysMatch() {
        val root = repoRoot()
        val files = stringResourceFiles(root)
        assertTrue("no strings.xml under android/ or shared/", files.isNotEmpty())
        val problems = mutableListOf<String>()
        files.groupBy(::pairKey).toSortedMap().forEach { (key, group) ->
            val english = group.find { it.parentFile.name == "values" }
            val persian = group.find { it.parentFile.name == "values-fa" }
            if (english == null || persian == null) {
                val missing = if (english == null) "values/strings.xml" else "values-fa/strings.xml"
                problems += "$key missing $missing"
                return@forEach
            }
            val englishKeys = resourceKeys(english.readText())
            val persianKeys = resourceKeys(persian.readText())
            val onlyEnglish = (englishKeys - persianKeys).sorted()
            val onlyPersian = (persianKeys - englishKeys).sorted()
            if (onlyEnglish.isNotEmpty()) {
                problems += "$key missing in values-fa: ${onlyEnglish.joinToString()}"
            }
            if (onlyPersian.isNotEmpty()) {
                problems += "$key missing in values: ${onlyPersian.joinToString()}"
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}

private fun stringResourceFiles(root: File): List<File> {
    val found = mutableListOf<File>()
    listOf("android", "shared").forEach { top ->
        walkStrings(File(root, top), found)
    }
    return found
}

private fun walkStrings(dir: File, found: MutableList<File>) {
    val children = dir.listFiles() ?: return
    children.forEach { child ->
        if (child.isDirectory) {
            if (child.name !in setOf("build", ".git", ".gradle")) walkStrings(child, found)
        } else if (child.name == "strings.xml" && child.parentFile.name in setOf("values", "values-fa")) {
            found += child
        }
    }
}

private fun pairKey(file: File): String {
    val path = file.invariantSeparatorsPath
    return path
        .replace("/values-fa/strings.xml", "/STRINGS")
        .replace("/values/strings.xml", "/STRINGS")
}

private fun resourceKeys(xml: String): Set<String> {
    val stripped = commentPattern.replace(xml, "")
    return tagPattern.findAll(stripped).mapNotNull { match ->
        val attrs = match.groupValues[2]
        if (notTranslatable.containsMatchIn(attrs)) return@mapNotNull null
        namePattern.find(attrs)?.groupValues?.get(1)
    }.toSet()
}

private val commentPattern = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
private val tagPattern = Regex("""<(string|plurals|string-array)\b([^>]*)>""")
private val namePattern = Regex("""\bname="([^"]+)"""")
private val notTranslatable = Regex("""\btranslatable\s*=\s*"false"""")

private fun repoRoot(): File {
    var dir = File(System.getProperty("user.dir")).absoluteFile
    while (true) {
        if (File(dir, "settings.gradle.kts").isFile) return dir
        dir = dir.parentFile ?: error("settings.gradle.kts not found from ${System.getProperty("user.dir")}")
    }
}
