// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import java.text.Normalizer

/** One letter of the side scroller and the first list position whose label starts with it. */
data class AlphabetEntry(
    val letter: String,
    val firstIndex: Int,
)

/** Shown for labels that start with a digit or with a script that has no letter of its own here. */
const val ALPHABET_OTHER: String = "#"

private const val PERSIAN_ORDER = "ابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"

/**
 * Only letters that really occur in [labels], in alphabet order: A-Z, then Persian letters in Persian order, then "#".
 * [AlphabetEntry.firstIndex] is the first position in [labels] (the list as shown) with that letter.
 */
fun alphabetIndex(labels: List<String>): List<AlphabetEntry> {
    val first = LinkedHashMap<String, Int>()
    labels.forEachIndexed { index, label ->
        val key = alphabetKey(label) ?: return@forEachIndexed
        if (key !in first) first[key] = index
    }
    return first.entries
        .sortedBy { alphabetRank(it.key) }
        .map { AlphabetEntry(it.key, it.value) }
}

/**
 * Index of the letter under a finger in a scroller whose letters share the height equally, top to bottom.
 * Values outside the column clamp to the first or last letter.
 */
fun alphabetTouchIndex(y: Float, height: Float, count: Int): Int {
    if (count <= 0 || height <= 0f) return 0
    val letterHeight = height / count.toFloat()
    return (y / letterHeight).toInt().coerceIn(0, count - 1)
}

/** Letter for one label, or null when the label has no letter or digit at all. Never throws. */
fun alphabetKey(label: String): String? {
    for (raw in label) {
        if (!raw.isLetterOrDigit()) continue
        if (raw.isDigit()) return ALPHABET_OTHER
        val persian = persianLetter(raw)
        if (persian != null) return persian.toString()
        val base = Normalizer.normalize(raw.toString(), Normalizer.Form.NFD).firstOrNull() ?: raw
        val upper = base.uppercaseChar()
        return if (upper in 'A'..'Z') upper.toString() else ALPHABET_OTHER
    }
    return null
}

private fun persianLetter(char: Char): Char? {
    val mapped = when (char) {
        'ي', 'ى', 'ئ' -> 'ی'
        'ك' -> 'ک'
        'آ', 'أ', 'إ', 'ٱ' -> 'ا'
        'ة', 'ۀ' -> 'ه'
        'ؤ' -> 'و'
        else -> char
    }
    return if (PERSIAN_ORDER.indexOf(mapped) >= 0) mapped else null
}

private fun alphabetRank(key: String): Int {
    val char = key.single()
    if (char in 'A'..'Z') return char - 'A'
    val persian = PERSIAN_ORDER.indexOf(char)
    if (persian >= 0) return 100 + persian
    return 1_000
}