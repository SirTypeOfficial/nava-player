// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

object CredentialPrefill {
    /**
     * Stored credentials (typed by the user on the advanced screen) always win. Otherwise the
     * build-time keys are used when [allowBuildPrefill] is true and both values are real.
     * Build-time keys come from a properties file outside the repository; a build without that
     * file carries `0` and `""` and the user is asked at runtime.
     */
    fun select(
        stored: TelegramCredentials?,
        buildApiId: Int,
        buildApiHash: String,
        allowBuildPrefill: Boolean,
    ): TelegramCredentials? {
        if (stored != null && stored.apiId != 0 && stored.apiHash.isNotEmpty()) return stored
        if (allowBuildPrefill && buildApiId != 0 && buildApiHash.isNotEmpty()) {
            return TelegramCredentials(buildApiId, buildApiHash)
        }
        return null
    }

    /** True when this build carries usable keys, so the credential step can be skipped. */
    fun hasBuildKeys(buildApiId: Int, buildApiHash: String): Boolean =
        buildApiId != 0 && buildApiHash.isNotBlank()
}