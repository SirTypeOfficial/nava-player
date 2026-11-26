// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import java.text.Collator
import java.util.Locale

/**
 * Same collator the folder list already uses: [Collator.SECONDARY], so case does not split names.
 * Persian letter order follows the locale. Arabic ي and ك are folded first by [collationKey].
 */
fun sortingCollator(locale: Locale = Locale.getDefault()): TrackCollator {
    val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
    return TrackCollator { left, right ->
        collator.compare(collationKey(left), collationKey(right))
    }
}
