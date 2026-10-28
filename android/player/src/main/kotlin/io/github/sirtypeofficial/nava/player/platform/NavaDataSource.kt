// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import io.github.sirtypeofficial.nava.telegram.TelegramClient

@OptIn(UnstableApi::class)
class NavaDataSource(
    private val local: DataSource,
    private val telegram: DataSource,
) : DataSource {
    private var active: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        local.addTransferListener(transferListener)
        telegram.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val chosen = if (dataSpec.uri.scheme == TELEGRAM_URI_SCHEME) telegram else local
        active = chosen
        return chosen.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        checkNotNull(active).read(buffer, offset, length)

    override fun getUri(): Uri? = active?.uri

    override fun close() {
        try {
            active?.close()
        } finally {
            active = null
        }
    }
}

@OptIn(UnstableApi::class)
fun navaDataSourceFactory(context: Context, client: TelegramClient): DataSource.Factory {
    val local = ResolvingDataSource.Factory(DefaultDataSource.Factory(context)) { spec -> spec }
    return DataSource.Factory {
        NavaDataSource(local.createDataSource(), TdlibDataSource(client))
    }
}
