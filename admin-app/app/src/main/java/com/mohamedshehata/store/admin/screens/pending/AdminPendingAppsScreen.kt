package com.mohamedshehata.store.admin.screens.pending

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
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
import com.mohamedshehata.store.admin.viewmodel.AdminPendingAppsViewModel
import com.mohamedshehata.store.core.data.model.AppVersion
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ConfirmDialog
import com.mohamedshehata.store.core.ui.common.DangerButton
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.screens.visitor.formatSize

/**
 * طلبات النشر: كل طلب ببياناته الكاملة، ومعاينة الملف، ثم موافقة أو رفض.
 * الموافقة تغيّر الحالة وتشغّل خط النشر في GitHub Actions.
 */
@Composable
fun AdminPendingAppsScreen(
    onBack: () -> Unit,
    viewModel: AdminPendingAppsViewModel = viewModel(factory = AdminPendingAppsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var rejectTarget by remember { mutableStateOf<StoreApp?>(null) }
    var deleteTarget by remember { mutableStateOf<StoreApp?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var rejectVersionTarget by remember { mutableStateOf<AppVersion?>(null) }
    var rejectVersionReason by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.load() }

    StoreScreen(title = stringResource(R.string.admin_pending_title), onBack = onBack) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

        // قائمة واحدة حتى يصل التمرير وقارئ الشاشة لكل الطلبات
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            if (state.isLoading) item { LoadingView() }
            state.error?.let { error -> item { ErrorView(error = error, onRetry = viewModel::load) } }

            if (state.versions.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.admin_pending_versions_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                items(state.versions, key = { "v-" + it.id }) { version ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.admin_version_line,
                                    version.versionName,
                                    version.versionCode,
                                    state.appNames[version.appId] ?: version.appId
                                ),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (version.changelog.isNotBlank()) {
                                Text(text = version.changelog, style = MaterialTheme.typography.bodyMedium)
                            }
                            PrimaryButton(
                                text = stringResource(R.string.admin_version_approve),
                                onClick = { viewModel.approveVersion(version) },
                                enabled = state.busyAppId == null
                            )
                            SecondaryButton(
                                text = stringResource(R.string.admin_reject),
                                onClick = {
                                    rejectVersionReason = ""
                                    rejectVersionTarget = version
                                }
                            )
                        }
                    }
                }
            }

            if (!state.isLoading && state.apps.isEmpty() && state.versions.isEmpty()) {
                item { EmptyView(message = stringResource(R.string.admin_pending_empty)) }
            }
                items(state.apps, key = { it.id }) { app ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = app.displayName, style = MaterialTheme.typography.titleLarge)
                            Text(text = app.storeNameEn, style = MaterialTheme.typography.bodyMedium)
                            Text(text = app.shortDescription, style = MaterialTheme.typography.bodyLarge)
                            Text(text = app.longDescription, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = stringResource(R.string.admin_app_package, app.packageName),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.admin_app_version,
                                    app.versionName,
                                    app.versionCode
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(com.mohamedshehata.store.feature.R.string.app_size, formatSize(app.apkSizeBytes)),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val sha = app.apkSha256
                            if (sha.isNullOrBlank()) {
                                Text(
                                    text = stringResource(R.string.admin_app_apk_missing),
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.admin_app_sha, sha),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            PrimaryButton(
                                text = stringResource(R.string.admin_approve),
                                onClick = { viewModel.approve(app.id) },
                                enabled = state.busyAppId == null
                            )
                            SecondaryButton(
                                text = stringResource(R.string.admin_reject),
                                onClick = {
                                    rejectReason = ""
                                    rejectTarget = app
                                }
                            )
                            SecondaryButton(
                                text = stringResource(R.string.admin_hide_app),
                                onClick = { viewModel.hide(app.id) }
                            )
                            DangerButton(
                                text = stringResource(R.string.admin_delete_app),
                                onClick = { deleteTarget = app }
                            )
                        }
                    }
                }
        }
        }
    }

    rejectVersionTarget?.let { version ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { rejectVersionTarget = null },
            title = { Text(stringResource(R.string.admin_reject)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.appNames[version.appId] ?: version.appId)
                    AppTextField(
                        label = stringResource(R.string.admin_reject_reason),
                        helperText = stringResource(R.string.hint_reject_reason),
                        value = rejectVersionReason,
                        onValueChange = { rejectVersionReason = it },
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.rejectVersion(version.id, rejectVersionReason)
                        rejectVersionTarget = null
                    },
                    // سبب الرفض إجباري: المطوّر يجب أن يعرف ما يجب إصلاحه
                    enabled = rejectVersionReason.isNotBlank()
                ) { Text(stringResource(R.string.admin_reject_confirm)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { rejectVersionTarget = null }) {
                    Text(stringResource(com.mohamedshehata.store.core.R.string.common_cancel))
                }
            }
        )
    }

    rejectTarget?.let { app ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text(stringResource(R.string.admin_reject)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(app.displayName)
                    AppTextField(
                        label = stringResource(R.string.admin_reject_reason),
                        helperText = stringResource(R.string.hint_reject_reason),
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.reject(app.id, rejectReason)
                        rejectTarget = null
                    },
                    enabled = rejectReason.isNotBlank()
                ) { Text(stringResource(R.string.admin_reject_confirm)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { rejectTarget = null }) {
                    Text(stringResource(com.mohamedshehata.store.core.R.string.common_cancel))
                }
            }
        )
    }

    deleteTarget?.let { app ->
        ConfirmDialog(
            title = stringResource(R.string.admin_delete_app),
            message = stringResource(R.string.admin_delete_app_confirm),
            confirmText = stringResource(R.string.admin_delete_app),
            destructive = true,
            onConfirm = {
                viewModel.delete(app.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
