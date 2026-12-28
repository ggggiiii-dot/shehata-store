package com.mohamedshehata.store.feature.screens.developer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.ui.common.ConfirmDialog
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.SmallTextButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.MyAppsViewModel

/** تطبيقاتي: كل تطبيق بحالته، مع مدخل الإحصائيات والحذف. */
@Composable
fun MyAppsScreen(
    onBack: () -> Unit,
    onOpenStats: (String) -> Unit,
    viewModel: MyAppsViewModel = viewModel(factory = MyAppsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<StoreApp?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }

    StoreScreen(title = stringResource(R.string.my_apps_title), onBack = onBack) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(error = state.error!!, onRetry = viewModel::load)
                state.apps.isEmpty() -> EmptyView(message = stringResource(R.string.my_apps_empty))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.apps, key = { it.id }) { app ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = app.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(text = statusLabel(app.status), style = MaterialTheme.typography.bodyMedium)
                                val rejection = app.rejectionReason
                                if (app.status == StoreApp.STATUS_REJECTED && !rejection.isNullOrBlank()) {
                                    Text(
                                        text = stringResource(R.string.app_version_rejected_reason, rejection),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.app_downloads, app.downloadCount),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallTextButton(
                                        text = stringResource(R.string.my_apps_stats),
                                        onClick = { onOpenStats(app.id) }
                                    )
                                    SmallTextButton(
                                        text = stringResource(R.string.my_apps_delete),
                                        onClick = { pendingDelete = app }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { app ->
        ConfirmDialog(
            title = stringResource(R.string.my_apps_delete_confirm_title),
            message = stringResource(R.string.my_apps_delete_confirm_message),
            confirmText = stringResource(com.mohamedshehata.store.core.R.string.common_delete),
            destructive = true,
            onConfirm = {
                viewModel.delete(app.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun statusLabel(status: String): String = when (status) {
    StoreApp.STATUS_APPROVED -> stringResource(R.string.app_status_approved)
    StoreApp.STATUS_REJECTED -> stringResource(R.string.app_status_rejected)
    StoreApp.STATUS_HIDDEN -> stringResource(R.string.app_status_hidden)
    else -> stringResource(R.string.app_status_pending)
}
