// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.diagnostics.DebugLog
import io.github.sirtypeofficial.nava.ui.format.isolate
import org.koin.core.context.GlobalContext

@Composable
fun DebugLogRoute(onBack: () -> Unit) {
    val log = remember { GlobalContext.get().get<DebugLog>() }
    var lines by remember { mutableStateOf(log.lines()) }
    val clipboard = LocalClipboardManager.current
    SettingsPage(title = stringResource(R.string.settings_debug_log), onBack = onBack) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NavaSpacing.sm),
        ) {
            TextButton(
                onClick = { clipboard.setText(AnnotatedString(log.text())) },
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) {
                Text(stringResource(R.string.settings_debug_log_copy))
            }
            TextButton(
                onClick = {
                    log.clear()
                    lines = log.lines()
                },
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) {
                Text(stringResource(R.string.settings_debug_log_clear))
            }
        }
        if (lines.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_debug_log_empty),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            lines.forEach { line ->
                Text(
                    text = isolate(line),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .testTag("debug_log_line")
                        .fillMaxWidth()
                        .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                )
            }
        }
    }
}
