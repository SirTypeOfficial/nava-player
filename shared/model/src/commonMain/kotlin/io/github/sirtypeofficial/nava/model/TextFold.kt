// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors
// Portions derived from GramMusic for iOS (GPL-2.0-or-later), commit 8eb5080 onward.

package io.github.sirtypeofficial.nava.model

object TextFold {
    fun fold(input: String): String {
        val unified = buildString(input.length) {
            for (ch in input) {
                append(unify(ch))
            }
        }
        val decomposed = nfkd(unified)
        val lowered = buildString(decomposed.length) {
            for (ch in decomposed) {
                if (ch.category != CharCategory.NON_SPACING_MARK) {
                    append(ch.lowercase())
                }
            }
        }
        val spaced = buildString(lowered.length) {
            for (ch in lowered) {
                if (isLetterOrNumber(ch)) append(ch) else append(' ')
            }
        }
        return spaced.replace(WHITESPACE, " ").trim()
    }

    fun tokens(input: String): List<String> =
        fold(input).split(' ').filter { it.isNotEmpty() }

    private fun unify(ch: Char): Char = when (ch) {
        'ي', 'ى', 'ئ' -> 'ی'
        'ك' -> 'ک'
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ة' -> 'ه'
        'ؤ' -> 'و'
        '\u200C', '\u200D', '\u200E', '\u200F' -> ' '
        '٠', '۰' -> '0'
        '١', '۱' -> '1'
        '٢', '۲' -> '2'
        '٣', '۳' -> '3'
        '٤', '۴' -> '4'
        '٥', '۵' -> '5'
        '٦', '۶' -> '6'
        '٧', '۷' -> '7'
        '٨', '۸' -> '8'
        '٩', '۹' -> '9'
        else -> ch
    }

    private fun isLetterOrNumber(ch: Char): Boolean = when (ch.category) {
        CharCategory.UPPERCASE_LETTER,
        CharCategory.LOWERCASE_LETTER,
        CharCategory.TITLECASE_LETTER,
        CharCategory.MODIFIER_LETTER,
        CharCategory.OTHER_LETTER,
        CharCategory.DECIMAL_DIGIT_NUMBER,
        CharCategory.LETTER_NUMBER,
        CharCategory.OTHER_NUMBER,
        -> true
        else -> false
    }

    private val WHITESPACE = Regex(" +")
}

internal expect fun nfkd(input: String): String
