// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import kotlinx.coroutines.flow.MutableStateFlow

enum class EqualizerSupport { Unknown, Ready, Missing }

class EqualizerStatus {
    val support = MutableStateFlow(EqualizerSupport.Unknown)
    val presets = MutableStateFlow<List<String>>(emptyList())
    val bandCount = MutableStateFlow(0)
    val levelMin = MutableStateFlow(-1_500)
    val levelMax = MutableStateFlow(1_500)
}
