// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.telegram

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.sirtypeofficial.nava.BuildConfig
import io.github.sirtypeofficial.nava.ENABLE_TELEGRAM_SIGN_IN
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.CredentialPrefill
import io.github.sirtypeofficial.nava.telegram.platform.TelegramCredentialStore
import org.koin.core.context.GlobalContext

/**
 * Phone, QR, custom API keys, and chat selection.
 * Temporarily hidden for 0.8.1+. The implementation below stays in the repo. Do not delete it.
 */
@Composable
fun TelegramRoute(
    onBack: () -> Unit,
    credentialOverride: Boolean = false,
    onOpenAdvanced: () -> Unit = {},
) {
    if (!ENABLE_TELEGRAM_SIGN_IN) {
        TelegramSignInParked(onBack)
        return
    }
    val koin = remember { GlobalContext.get() }
    val builtIn = CredentialPrefill.hasBuildKeys(BuildConfig.TELEGRAM_API_ID, BuildConfig.TELEGRAM_API_HASH)
    val viewModel = viewModel(key = if (credentialOverride) "telegram-keys" else "telegram") {
        val store = koin.get<TelegramCredentialStore>()
        val stored = store.load()
        val prefill = CredentialPrefill.select(
            stored = stored,
            buildApiId = BuildConfig.TELEGRAM_API_ID,
            buildApiHash = BuildConfig.TELEGRAM_API_HASH,
            allowBuildPrefill = true,
        )
        TelegramLoginViewModel(
            client = koin.get(),
            initialApiId = prefill?.apiId?.toString().orEmpty(),
            initialApiHash = prefill?.apiHash.orEmpty(),
            hasStoredCredentials = { store.load() != null },
            clearStoredCredentials = { store.clear() },
            builtInCredentials = builtIn,
            credentialOverride = credentialOverride,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    TelegramLoginScreen(
        state = state,
        onBack = onBack,
        onApiId = viewModel::onApiId,
        onApiHash = viewModel::onApiHash,
        onPhone = viewModel::onPhone,
        onCode = viewModel::onCode,
        onPassword = viewModel::onPassword,
        onSubmitCredentials = viewModel::submitCredentials,
        onSubmitPhone = viewModel::submitPhone,
        onSubmitCode = viewModel::submitCode,
        onSubmitPassword = viewModel::submitPassword,
        onLogOut = viewModel::logOut,
        onOpenAdvanced = onOpenAdvanced,
        onUseBuiltIn = viewModel::useBuiltInKeys,
        onRequestQr = viewModel::requestQrCode,
        onUsePhone = viewModel::usePhoneNumber,
        sources = { TelegramSourcesRoute() },
    )
}

@Composable
private fun TelegramSignInParked(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_telegram)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )
        Text(
            text = stringResource(R.string.telegram_sign_in_parked_body),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(NavaSpacing.lg),
        )
    }
}

/**
 * Login steps for phone, QR, password, and custom API keys.
 * Not shown while [ENABLE_TELEGRAM_SIGN_IN] is false. Do not delete this screen.
 */
@Composable
fun TelegramLoginScreen(
    state: TelegramLoginUiState,
    onBack: () -> Unit,
    onApiId: (String) -> Unit,
    onApiHash: (String) -> Unit,
    onPhone: (String) -> Unit,
    onCode: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSubmitCredentials: () -> Unit,
    onSubmitPhone: () -> Unit,
    onSubmitCode: () -> Unit,
    onSubmitPassword: () -> Unit,
    onLogOut: () -> Unit,
    onOpenAdvanced: () -> Unit = {},
    onUseBuiltIn: () -> Unit = {},
    onRequestQr: () -> Unit = {},
    onUsePhone: () -> Unit = {},
    sources: @Composable () -> Unit = {},
) {
    val step = state.step
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_telegram)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        ) {
            when {
                state.auth is AuthState.Unavailable || step is AuthState.Unavailable -> UnavailableBody()
                step is AuthState.LoggingOut || state.auth is AuthState.LoggingOut -> {
                    Text(stringResource(R.string.telegram_signing_out), style = MaterialTheme.typography.bodyLarge)
                }
                state.connecting &&
                    step !is AuthState.Ready && state.auth !is AuthState.Ready &&
                    step !is AuthState.WaitCode && step !is AuthState.WaitPassword &&
                    step !is AuthState.WaitOtherDevice &&
                    step !is AuthState.LoggingOut && state.auth !is AuthState.LoggingOut -> ConnectingBody()
                step is AuthState.Ready || state.auth is AuthState.Ready -> {
                    ConnectedBody(
                        enabled = !state.submitting && state.retryAfterSeconds <= 0,
                        onLogOut = onLogOut,
                    )
                    sources()
                }
                step is AuthState.WaitPassword -> PasswordBody(state, onPassword, onSubmitPassword)
                step is AuthState.WaitCode -> CodeBody(state, onCode, onSubmitCode)
                step is AuthState.WaitOtherDevice -> QrBody(step.link, state.canSubmit, onUsePhone)
                step is AuthState.WaitPhone -> PhoneBody(state, onPhone, onSubmitPhone, onRequestQr)
                step is AuthState.Closed -> {
                    Text(stringResource(R.string.settings_telegram_signed_out), style = MaterialTheme.typography.bodyLarge)
                }
                state.builtInCredentials && !state.credentialOverride -> ConnectingBody()
                else -> CredentialsBody(state, onApiId, onApiHash, onSubmitCredentials, onUseBuiltIn)
            }
            if (state.builtInCredentials && !state.credentialOverride) {
                TextButton(onClick = onOpenAdvanced, modifier = Modifier.padding(top = NavaSpacing.sm)) {
                    Text(stringResource(R.string.settings_telegram_advanced))
                }
                Text(
                    text = stringResource(R.string.settings_telegram_advanced_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FailureText(state.failure, state.retryAfterSeconds)
        }
    }
}

@Composable
private fun UnavailableBody() {
    Text(stringResource(R.string.telegram_unavailable_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_unavailable_body),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun ConnectingBody() {
    CircularProgressIndicator()
    Text(
        text = stringResource(R.string.telegram_connecting),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun CredentialsBody(
    state: TelegramLoginUiState,
    onApiId: (String) -> Unit,
    onApiHash: (String) -> Unit,
    onSubmit: () -> Unit,
    onUseBuiltIn: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    Text(stringResource(R.string.telegram_credentials_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_credentials_body),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (state.builtInCredentials) {
        Text(
            text = stringResource(R.string.telegram_credentials_builtin),
            modifier = Modifier.padding(top = NavaSpacing.sm),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    TextButton(onClick = { uriHandler.openUri("https://my.telegram.org") }) {
        Text(stringResource(R.string.telegram_credentials_link))
    }
    OutlinedTextField(
        value = state.apiId,
        onValueChange = onApiId,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.telegram_api_id)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    OutlinedTextField(
        value = state.apiHash,
        onValueChange = onApiHash,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NavaSpacing.sm),
        label = { Text(stringResource(R.string.telegram_api_hash)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
    )
    SubmitButton(
        text = stringResource(R.string.telegram_continue),
        enabled = state.canSubmit && state.apiId.toIntOrNull()?.let { it != 0 } == true && state.apiHash.isNotBlank(),
        onClick = onSubmit,
    )
    if (state.builtInCredentials) {
        TextButton(onClick = onUseBuiltIn) {
            Text(stringResource(R.string.telegram_use_builtin))
        }
    }
}

@Composable
private fun PhoneBody(
    state: TelegramLoginUiState,
    onPhone: (String) -> Unit,
    onSubmit: () -> Unit,
    onRequestQr: () -> Unit,
) {
    Text(stringResource(R.string.telegram_phone_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_phone_body),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    OutlinedTextField(
        value = state.phone,
        onValueChange = onPhone,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NavaSpacing.sm),
        label = { Text(stringResource(R.string.telegram_phone)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
    )
    SubmitButton(
        text = stringResource(R.string.telegram_continue),
        enabled = state.canSubmit && state.phone.isNotBlank(),
        onClick = onSubmit,
    )
    TextButton(
        onClick = onRequestQr,
        enabled = state.canSubmit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch),
    ) {
        Text(stringResource(R.string.telegram_qr_login))
    }
}

@Composable
private fun QrBody(link: String, enabled: Boolean, onUsePhone: () -> Unit) {
    Text(stringResource(R.string.telegram_qr_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_qr_steps),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    LoginQrImage(link)
    QrRefreshAnnouncement(link)
    TextButton(
        onClick = onUsePhone,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch),
    ) {
        Text(stringResource(R.string.telegram_qr_use_phone))
    }
}

@Composable
private fun LoginQrImage(link: String) {
    val description = stringResource(R.string.telegram_qr_code)
    val bitmap by produceState<ImageBitmap?>(initialValue = null, link) {
        value = withContext(Dispatchers.Default) {
            runCatching { encodeLoginQr(link).toImageBitmap() }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .padding(top = NavaSpacing.md)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(QrSize)
                .background(Color.White)
                .semantics { contentDescription = description },
        ) {
            val image = bitmap
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                )
            }
        }
    }
}

@Composable
private fun QrRefreshAnnouncement(link: String) {
    var baseline by remember { mutableStateOf(link) }
    var showRefresh by remember { mutableStateOf(false) }
    SideEffect {
        if (link != baseline) showRefresh = true
        baseline = link
    }
    if (showRefresh) {
        key(link) {
            Text(
                text = stringResource(R.string.telegram_qr_refreshed),
                modifier = Modifier
                    .padding(top = NavaSpacing.sm)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private val QrSize = 280.dp

@Composable
private fun CodeBody(
    state: TelegramLoginUiState,
    onCode: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val info = (state.step as? AuthState.WaitCode)?.codeInfo
    Text(stringResource(R.string.telegram_code_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_code_body),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (info != null && info.length > 0) {
        Text(
            text = stringResource(R.string.telegram_code_length, info.length),
            modifier = Modifier.padding(top = NavaSpacing.xs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    OutlinedTextField(
        value = state.code,
        onValueChange = onCode,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NavaSpacing.sm),
        label = { Text(stringResource(R.string.telegram_code)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    SubmitButton(
        text = stringResource(R.string.telegram_continue),
        enabled = state.canSubmit && state.code.isNotBlank(),
        onClick = onSubmit,
    )
}

@Composable
private fun PasswordBody(
    state: TelegramLoginUiState,
    onPassword: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val hint = (state.step as? AuthState.WaitPassword)?.hint.orEmpty()
    Text(stringResource(R.string.telegram_password_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_password_body),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (hint.isNotEmpty()) {
        Text(
            text = stringResource(R.string.telegram_password_hint, hint),
            modifier = Modifier.padding(top = NavaSpacing.xs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    OutlinedTextField(
        value = state.password,
        onValueChange = onPassword,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NavaSpacing.sm),
        label = { Text(stringResource(R.string.telegram_password)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    )
    SubmitButton(
        text = stringResource(R.string.telegram_continue),
        enabled = state.canSubmit && state.password.isNotEmpty(),
        onClick = onSubmit,
    )
}

@Composable
private fun ConnectedBody(enabled: Boolean, onLogOut: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Text(stringResource(R.string.telegram_connected_title), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(R.string.telegram_connected_body),
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyLarge,
    )
    SubmitButton(
        text = stringResource(R.string.telegram_log_out),
        enabled = enabled,
        onClick = { confirm = true },
    )
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.telegram_log_out_title)) },
            text = { Text(stringResource(R.string.telegram_log_out_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = false
                        onLogOut()
                    },
                ) { Text(stringResource(R.string.telegram_log_out)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun FailureText(failure: AuthErrorType?, retryAfterSeconds: Int) {
    if (failure == null) return
    val text = when (failure) {
        AuthErrorType.InvalidPhone -> stringResource(R.string.err_auth_phone)
        AuthErrorType.InvalidCode -> stringResource(R.string.err_auth_code)
        AuthErrorType.InvalidPassword -> stringResource(R.string.err_auth_password)
        AuthErrorType.InvalidCredentials -> stringResource(R.string.err_auth_credentials)
        AuthErrorType.FloodWait -> stringResource(R.string.err_auth_flood, retryAfterSeconds)
        AuthErrorType.RegistrationNotSupported -> stringResource(R.string.err_auth_registration)
        AuthErrorType.QrExpired -> stringResource(R.string.err_auth_qr)
        AuthErrorType.Network -> stringResource(R.string.err_auth_network)
        AuthErrorType.Unsupported -> stringResource(R.string.err_auth_unsupported)
        AuthErrorType.Unknown -> stringResource(R.string.err_auth_unknown)
    }
    Text(
        text = text,
        modifier = Modifier.padding(top = NavaSpacing.sm),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun SubmitButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NavaSpacing.lg)
            .heightIn(min = NavaSpacing.touch),
    ) {
        Text(text)
    }
}

private val TelegramLoginUiState.canSubmit: Boolean
    get() = !submitting && retryAfterSeconds <= 0
