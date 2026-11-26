// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import io.github.sirtypeofficial.nava.library.HomeItem

/**
 * Continue listening is the idle resume row.
 * It is hidden while audio is playing, and hidden when the last song is gone.
 */
fun continueListeningVisible(isPlaying: Boolean, resume: HomeItem.Resume?): Boolean {
    if (isPlaying || resume == null || resume.copyIds.isEmpty()) return false
    val index = resume.startIndex.coerceIn(0, resume.copyIds.lastIndex)
    return resume.copyIds[index].isNotBlank()
}
