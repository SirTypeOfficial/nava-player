// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package nava

import java.io.File
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters

abstract class TdlibMarkerValueSource : ValueSource<Boolean, TdlibMarkerValueSource.Params> {
    interface Params : ValueSourceParameters {
        val directory: Property<String>
    }

    override fun obtain(): Boolean =
        File(parameters.directory.get(), "java/org/drinkless/tdlib/TdApi.java").isFile
}
