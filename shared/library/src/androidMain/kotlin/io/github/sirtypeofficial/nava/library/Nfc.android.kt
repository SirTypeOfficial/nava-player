// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import java.text.Normalizer

internal actual fun nfc(input: String): String =
    Normalizer.normalize(input, Normalizer.Form.NFC)
