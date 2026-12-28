package com.mohamedshehata.store.admin.screens.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.admin.R
import com.mohamedshehata.store.admin.viewmodel.AdminReportsViewModel
import com.mohamedshehata.store.core.data.model.ReportItem
import com.mohamedshehata.store.core.ui.common.ConfirmDialog
import com.mohamedshehata.store.core.ui.common.DangerButton
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.core.util.IsoTime

/** الإبلاغات المفتوحة عن الصفحات، مع قرار لكل إبلاغ. */
@Composable
fun AdminReportsScreen(
    onBack: () -> Unit,
    viewModel: AdminReportsViewModel = viewModel(factory = AdminReportsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<ReportItem?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }

    StoreScreen(title = stringResource(R.string.admin_reports_title), onBack = onBack) { padding: PaddingValues ->
        when {
            state.isLoading -> LoadingView(modifier = Modifier.padding(padding))
            state.error != null -> ErrorView(
                error = state.error!!,
                modifier = Modifier.padding(padding),
                onRetry = viewModel::load
            )
            state.reports.isEmpty() -> EmptyView(
                modifier = Modifier.padding(padding),
                message = stringResource(R.string.admin_reports_empty)
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(state.reports, key = { it.id }) { report ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.admin_report_reason, report.reason),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.admin_report_page,
                                    report.developer?.displayName ?: report.developerId
                                ),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            val details = report.details
                            if (!details.isNullOrBlank()) {
                                Text(text = details, style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(
                                text = IsoTime.toDisplayDate(report.createdAt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SecondaryButton(
                                text = stringResource(R.string.admin_report_dismiss),
                                onClick = { viewModel.dismiss(report.id) }
                            )
                            DangerButton(
                                text = stringResource(R.string.admin_report_delete_page),
                                onClick = { deleteTarget = report }
                            )
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { report ->
        ConfirmDialog(
            title = stringResource(R.string.admin_report_delete_page),
            message = stringResource(R.string.admin_report_delete_confirm),
            confirmText = stringResource(R.string.admin_report_delete_page),
            destructive = true,
            onConfirm = {
                viewModel.deletePage(report.id, report.developerId)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
