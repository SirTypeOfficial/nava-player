// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.settings.LrcLibHttpResult
import io.github.sirtypeofficial.nava.settings.LrcLibOutcome
import io.github.sirtypeofficial.nava.settings.LrcLibQuery
import io.github.sirtypeofficial.nava.settings.LRCLIB_TIMEOUT_MS
import io.github.sirtypeofficial.nava.settings.LrcLibGateway
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException

class LrcLibHttp(
    private val userAgent: String,
) {
    fun lookup(query: LrcLibQuery): LrcLibOutcome =
        LrcLibGateway { path -> httpGet(path, userAgent) }.lookup(query)
}

internal fun httpGet(path: String, userAgent: String): LrcLibHttpResult {
    val connection = URL("https://lrclib.net$path").openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "GET"
        connection.connectTimeout = LRCLIB_TIMEOUT_MS
        connection.readTimeout = LRCLIB_TIMEOUT_MS
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", userAgent)
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        LrcLibHttpResult(status, body)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        LrcLibHttpResult(status = 0, body = "")
    } finally {
        connection.disconnect()
    }
}
