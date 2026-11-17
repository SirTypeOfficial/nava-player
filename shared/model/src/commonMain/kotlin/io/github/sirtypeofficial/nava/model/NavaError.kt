// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

sealed interface NavaError {
    val code: String

    sealed interface Auth : NavaError {
        data object InvalidCredentials : Auth {
            override val code = "auth.credentials"
        }

        data object InvalidPhone : Auth {
            override val code = "auth.phone"
        }

        data object InvalidCode : Auth {
            override val code = "auth.code"
        }

        data object CodeExpired : Auth {
            override val code = "auth.code.expired"
        }

        data object InvalidPassword : Auth {
            override val code = "auth.password"
        }

        data class FloodWait(val retryAfterSeconds: Int) : Auth {
            override val code = "auth.flood"
        }

        data object RegistrationNotSupported : Auth {
            override val code = "auth.registration"
        }

        data object QrExpired : Auth {
            override val code = "auth.qr"
        }
    }

    sealed interface Telegram : NavaError {
        data object Offline : Telegram {
            override val code = "tg.offline"
        }

        data object Deleted : Telegram {
            override val code = "tg.deleted"
        }

        data object UnsupportedFormat : Telegram {
            override val code = "tg.format"
        }

        data class Backend(val tdlibCode: Int) : Telegram {
            override val code = "tg.backend"
        }
    }

    sealed interface Storage : NavaError {
        data object PermissionMissing : Storage {
            override val code = "storage.permission"
        }

        data object Io : Storage {
            override val code = "storage.io"
        }

        data object NoSpace : Storage {
            override val code = "storage.space"
        }
    }

    sealed interface Playback : NavaError {
        data object NotPlayable : Playback {
            override val code = "play.not"
        }

        data object SourceTimeout : Playback {
            override val code = "play.timeout"
        }

        data object Decoder : Playback {
            override val code = "play.decoder"
        }

        data object ShizukuStopped : Playback {
            override val code = "play.shizuku"
        }
    }

    data class NotAvailable(val feature: String) : NavaError {
        override val code = "na.$feature"
    }

    data class NotFound(val subject: String) : NavaError {
        override val code = "missing.$subject"
    }

    data class Unknown(val debugId: String) : NavaError {
        override val code = "unknown"
    }
}

fun NavaError.userMessageKey(): String = when (this) {
    NavaError.Auth.InvalidCredentials -> "error_auth_credentials"
    NavaError.Auth.InvalidPhone -> "error_auth_phone"
    NavaError.Auth.InvalidCode -> "error_auth_code"
    NavaError.Auth.CodeExpired -> "error_auth_code_expired"
    NavaError.Auth.InvalidPassword -> "error_auth_password"
    is NavaError.Auth.FloodWait -> "error_auth_flood"
    NavaError.Auth.RegistrationNotSupported -> "error_auth_registration"
    NavaError.Auth.QrExpired -> "error_auth_qr"
    NavaError.Telegram.Offline -> "error_tg_offline"
    NavaError.Telegram.Deleted -> "error_tg_deleted"
    NavaError.Telegram.UnsupportedFormat -> "error_tg_format"
    is NavaError.Telegram.Backend -> "error_tg_backend"
    NavaError.Storage.PermissionMissing -> "error_storage_permission"
    NavaError.Storage.Io -> "error_storage_io"
    NavaError.Storage.NoSpace -> "error_storage_space"
    NavaError.Playback.NotPlayable -> "error_play_not"
    NavaError.Playback.SourceTimeout -> "error_play_timeout"
    NavaError.Playback.Decoder -> "error_play_decoder"
    NavaError.Playback.ShizukuStopped -> "shizuku_start_to_play"
    is NavaError.NotAvailable -> "error_not_available"
    is NavaError.NotFound -> "error_not_found"
    is NavaError.Unknown -> "error_unknown"
}
