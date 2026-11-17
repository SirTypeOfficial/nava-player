// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TelegramLoginUiState(
    val auth: AuthState = AuthState.NeedsCredentials,
    val step: AuthState = AuthState.NeedsCredentials,
    val failure: AuthErrorType? = null,
    val retryAfterSeconds: Int = 0,
    val submitting: Boolean = false,
    val connecting: Boolean = false,
    val storedCredentials: Boolean = false,
    val builtInCredentials: Boolean = false,
    val credentialOverride: Boolean = false,
    val apiId: String = "",
    val apiHash: String = "",
    val phone: String = "",
    val code: String = "",
    val password: String = "",
)

/**
 * Phone, QR, password, and custom API key steps.
 * Hidden for 0.8.1+ while ENABLE_TELEGRAM_SIGN_IN is false. Do not delete this class.
 */
class TelegramLoginViewModel(
    private val client: TelegramClient,
    private val initialApiId: String = "",
    private val initialApiHash: String = "",
    private val hasStoredCredentials: suspend () -> Boolean = { false },
    private val clearStoredCredentials: suspend () -> Unit = {},
    builtInCredentials: Boolean = false,
    credentialOverride: Boolean = false,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val skipCredentialStep = builtInCredentials && !credentialOverride
    private val mutable = MutableStateFlow(
        TelegramLoginUiState(
            step = if (skipCredentialStep) AuthState.WaitPhone else AuthState.NeedsCredentials,
            connecting = skipCredentialStep,
            apiId = initialApiId,
            apiHash = initialApiHash,
            builtInCredentials = builtInCredentials,
            credentialOverride = credentialOverride,
        ),
    )
    val state: StateFlow<TelegramLoginUiState> = mutable.asStateFlow()
    private var floodJob: Job? = null
    private var preferPhone = false

    init {
        viewModelScope.launch {
            client.authState.collect { applyAuth(it) }
        }
        viewModelScope.launch {
            val stored = withContext(ioDispatcher) { hasStoredCredentials() }
            if (stored) {
                mutable.update {
                    it.copy(
                        storedCredentials = true,
                        connecting = it.builtInCredentials && !it.credentialOverride &&
                            it.auth is AuthState.NeedsCredentials,
                    )
                }
                return@launch
            }
            // Built-in keys: submit before the credential form can be composed.
            if (skipCredentialStep) submitCredentials()
        }
    }

    fun onApiId(value: String) {
        mutable.update { it.copy(apiId = value.filter(Char::isDigit).take(12)) }
    }

    fun onApiHash(value: String) {
        mutable.update { it.copy(apiHash = value) }
    }

    fun onPhone(value: String) {
        mutable.update { it.copy(phone = value) }
    }

    fun onCode(value: String) {
        mutable.update { it.copy(code = value) }
    }

    fun onPassword(value: String) {
        mutable.update { it.copy(password = value) }
    }

    fun submitCredentials() {
        val apiId = mutable.value.apiId.toIntOrNull() ?: return
        val apiHash = mutable.value.apiHash.trim()
        if (apiId == 0 || apiHash.isEmpty()) return
        launchSubmit { client.setCredentials(apiId, apiHash) }
    }

    fun submitPhone() {
        val phone = mutable.value.phone.trim()
        if (phone.isEmpty()) return
        launchSubmit { client.submitPhone(phone) }
    }

    fun requestQrCode() {
        preferPhone = false
        val current = mutable.value.auth as? AuthState.WaitOtherDevice
        if (current != null) {
            mutable.update { it.copy(step = current, failure = null) }
            return
        }
        launchSubmit { client.requestQrCodeAuthentication() }
    }

    fun usePhoneNumber() {
        preferPhone = true
        mutable.update { it.copy(step = AuthState.WaitPhone) }
    }

    fun submitCode() {
        val code = mutable.value.code.trim()
        if (code.isEmpty()) return
        launchSubmit { client.submitCode(code) }
    }

    fun submitPassword() {
        val password = mutable.value.password
        if (password.isEmpty()) return
        launchSubmit { client.submitPassword(password) }
    }

    fun logOut() {
        launchSubmit { client.logOut() }
    }

    fun useBuiltInKeys() {
        viewModelScope.launch {
            withContext(ioDispatcher) { clearStoredCredentials() }
            mutable.update {
                it.copy(
                    storedCredentials = false,
                    apiId = initialApiId,
                    apiHash = initialApiHash,
                )
            }
        }
    }

    private fun launchSubmit(block: suspend () -> Unit) {
        val current = mutable.value
        if (current.submitting || current.retryAfterSeconds > 0) return
        viewModelScope.launch {
            mutable.update { it.copy(submitting = true) }
            try {
                block()
            } finally {
                mutable.update { it.copy(submitting = false) }
            }
        }
    }

    private fun applyAuth(auth: AuthState) {
        floodJob?.cancel()
        floodJob = null
        if (auth !is AuthState.WaitOtherDevice && auth !is AuthState.Error) preferPhone = false
        mutable.update { ui ->
            when (auth) {
                is AuthState.Error -> ui.copy(
                    auth = auth,
                    failure = auth.type,
                    retryAfterSeconds = auth.retryAfterSeconds,
                    submitting = false,
                    connecting = false,
                )
                else -> {
                    val holdCredentials = ui.builtInCredentials && !ui.credentialOverride &&
                        auth is AuthState.NeedsCredentials
                    val step = when {
                        holdCredentials -> AuthState.WaitPhone
                        preferPhone && auth is AuthState.WaitOtherDevice -> AuthState.WaitPhone
                        else -> auth
                    }
                    ui.copy(
                        auth = auth,
                        step = step,
                        failure = null,
                        retryAfterSeconds = 0,
                        submitting = false,
                        connecting = holdCredentials,
                    )
                }
            }
        }
        if (auth is AuthState.Error && auth.type == AuthErrorType.FloodWait && auth.retryAfterSeconds > 0) {
            floodJob = viewModelScope.launch {
                var left = auth.retryAfterSeconds
                while (left > 0) {
                    delay(1_000)
                    left -= 1
                    mutable.update { it.copy(retryAfterSeconds = left) }
                }
            }
        }
    }
}
