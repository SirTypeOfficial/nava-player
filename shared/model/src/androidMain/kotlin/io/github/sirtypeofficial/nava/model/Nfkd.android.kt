// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import java.text.Normalizer

internal actual fun nfkd(input: String): String =
    Normalizer.normalize(input, Normalizer.Form.NFKD)
