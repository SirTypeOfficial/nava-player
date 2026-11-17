// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.local.ScanReport
import io.github.sirtypeofficial.nava.local.decodeScanReport
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReportRoute(onBack: () -> Unit) {
    val koin = remember { GlobalContext.get() }
    val model = viewModel {
        ScanReportViewModel(
            repository = koin.get(),
            io = koin.get<NavaDispatchers>().io,
        )
    }
    val report by model.report.collectAsStateWithLifecycle()
    ScanReportScreen(report = report, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReportScreen(report: ScanReport?, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_scan_report)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
        )
        if (report == null) {
            Text(
                text = stringResource(R.string.scan_report_empty),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            val whenText = remember(report.scannedAtEpochMs) {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(report.scannedAtEpochMs))
            }
            ReportRow(stringResource(R.string.scan_report_time), whenText)
            ReportRow(stringResource(R.string.scan_report_seen), report.rowsSeen.toString())
            ReportRow(stringResource(R.string.scan_report_duration), report.droppedDuration.toString())
            ReportRow(stringResource(R.string.scan_report_folder), report.droppedFolder.toString())
            ReportRow(stringResource(R.string.scan_report_hidden), report.droppedHidden.toString())
            ReportRow(stringResource(R.string.scan_report_duplicate), report.droppedDuplicate.toString())
            ReportRow(stringResource(R.string.scan_report_unreadable), report.droppedUnreadable.toString())
            ReportRow(stringResource(R.string.scan_report_kept), report.kept.toString())
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

class ScanReportViewModel(
    private val repository: LibraryRepository,
    private val io: kotlinx.coroutines.CoroutineDispatcher,
) : ViewModel() {
    private val state = MutableStateFlow<ScanReport?>(null)
    val report: StateFlow<ScanReport?> = state.asStateFlow()

    init {
        viewModelScope.launch {
            state.value = withContext(io) { decodeScanReport(repository.readMeta(LibraryMetaKeys.LAST_SCAN_REPORT)) }
        }
    }
}
