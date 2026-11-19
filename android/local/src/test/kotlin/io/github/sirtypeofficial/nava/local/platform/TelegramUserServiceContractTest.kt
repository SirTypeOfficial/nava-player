// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.IBinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for item t1 (0.8.4). Shizuku stops a user service by sending transaction
 * FIRST_CALL_TRANSACTION + 16777114 ("void destroy() = 16777114;" in the AIDL). 0.8.3 declared destroy() without
 * that id, so Shizuku's call never reached it and one ":telegram" helper process leaked per app launch
 * (it also broke baseline-profile generation). Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TelegramUserServiceContractTest {
    private fun transaction(name: String): Int {
        val field = ITelegramDataService.Stub::class.java.getDeclaredField("TRANSACTION_$name")
        field.isAccessible = true
        return field.getInt(null)
    }

    @Test
    fun destroyUsesShizukusReservedTransactionCode() {
        assertEquals(IBinder.FIRST_CALL_TRANSACTION + 16777114, transaction("destroy"))
    }

    @Test
    fun dataCallsKeepStableLowCodes() {
        assertEquals(IBinder.FIRST_CALL_TRANSACTION + 1, transaction("listAudioCandidates"))
        assertEquals(IBinder.FIRST_CALL_TRANSACTION + 2, transaction("openFile"))
    }

    @Test
    fun serviceVersionIsBumpedSoStaleHelpersAreReplaced() {
        val field = ShizukuTelegramClient::class.java.getDeclaredField("SERVICE_VERSION")
        field.isAccessible = true
        assertTrue("SERVICE_VERSION must be >= 3 after the AIDL change", field.getInt(null) >= 3)
    }
}
