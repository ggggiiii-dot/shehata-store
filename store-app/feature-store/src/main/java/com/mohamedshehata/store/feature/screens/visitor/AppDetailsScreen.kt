package com.mohamedshehata.store.feature.screens.visitor

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.mohamedshehata.store.core.ui.common.ProgressStatus
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.model.Review
import com.mohamedshehata.store.core.install.DownloadState
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.core.util.IsoTime
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.util.ShareLauncher
import com.mohamedshehata.store.feature.viewmodel.AppDetailsViewModel

/**
 * صفحة التطبيق: العنوان فوقه زر باسم صفحة المطوّر (يرجع لها)،
 * وزر تثبيت يستخدم DownloadManager مع نسبة تنزيل لحظية،
 * ثم التقييم والمراجعات وعدد التنزيلات والحجم.
 */
@Composable
fun AppDetailsScreen(
    appId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onWriteReview: () -> Unit,
    viewModel: AppDetailsViewModel = viewModel(factory = AppDetailsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(appId) { viewModel.load(appId) }
    LifecycleResumeEffect(appId) {
        viewModel.onResume()
        onPauseOrDispose { }
    }

    val title = state.app?.displayName ?: stringResource(R.string.app_title)

    StoreScreen(
        title = title,
        onBack = onBack,
        actions = {
            val developer = state.developer
            if (developer != null) {
                TextButton(onClick = { onOpenPage(developer.username) }) {
                    Text(text = developer.displayName, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    ) { padding: PaddingValues ->
        val app = state.app
        when {
            state.isLoading -> LoadingView(modifier = Modifier.padding(padding))
            state.error != null && app == null -> ErrorView(error = state.error!!, modifier = Modifier.padding(padding))
            app == null -> LoadingView(modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                item {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                item {
                    Text(text = app.shortDescription, style = MaterialTheme.typography.bodyLarge)
                }
                item {
                    Text(
                        text = stringResource(R.string.app_size, formatSize(app.apkSizeBytes)),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.app_downloads, app.downloadCount),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                item {
                    Text(
                        text = if (app.ratingCount == 0) stringResource(R.string.app_no_rating)
                        else stringResource(
                            R.string.app_rating,
                            "%.1f".format(app.ratingAvg),
                            app.ratingCount
                        ),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.app_version, app.versionName, app.versionCode),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                item { InstallBlock(state = state, viewModel = viewModel, onInstallPermission = {
                    viewModel.openInstallPermissionSettings(context)
                }) }

                state.error?.let { error -> item { ErrorView(error = error) } }

                item {
                    SecondaryButton(
                        text = stringResource(R.string.app_share),
                        onClick = {
                            ShareLauncher.share(
                                context = context,
                                title = app.displayName,
                                text = context.getString(
                                    R.string.share_app_text,
                                    app.displayName,
                                    AppConfig.appUrl(app.id)
                                )
                            )
                        }
                    )
                }

                item {
                    Text(
                        text = stringResource(R.string.app_long_description),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                item { Text(text = app.longDescription, style = MaterialTheme.typography.bodyLarge) }

                if (app.permissions.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.app_permissions),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    item { Text(text = app.permissions.joinToString("\n"), style = MaterialTheme.typography.bodyLarge) }
                }

                val changelog = app.changelog
                if (!changelog.isNullOrBlank()) {
                    item {
                        Text(
                            text = stringResource(R.string.app_changelog),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    item { Text(text = changelog, style = MaterialTheme.typography.bodyLarge) }
                }

                item {
                    Text(
                        text = stringResource(R.string.app_reviews_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                item {
                    PrimaryButton(
                        text = stringResource(R.string.app_write_review),
                        onClick = onWriteReview
                    )
                }
                if (state.reviews.isEmpty()) {
                    item { Text(text = stringResource(R.string.app_stats_reviews_empty)) }
                } else {
                    items(state.reviews, key = { it.id }) { review ->
                        ReviewRow(review = review)
                    }
                }
            }
        }
    }
}

/** كتلة التثبيت: زر، شريط نسبة تنزيل، وحالة واضحة لكل مرحلة. */
@Composable
private fun InstallBlock(
    state: com.mohamedshehata.store.feature.viewmodel.AppDetailsUiState,
    viewModel: AppDetailsViewModel,
    onInstallPermission: () -> Unit
) {
    val download = state.downloadState
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        when (download.status) {
            DownloadState.Status.IDLE -> {
                if (!state.canInstall) {
                    SecondaryButton(
                        text = stringResource(com.mohamedshehata.store.core.R.string.install_permission_button),
                        onClick = onInstallPermission
                    )
                } else {
                    PrimaryButton(
                        text = if (state.isInstalled) stringResource(R.string.app_update_install)
                        else stringResource(R.string.app_install),
                        onClick = viewModel::startDownload
                    )
                }
            }
            DownloadState.Status.RUNNING, DownloadState.Status.PAUSED -> {
                ProgressStatus(
                    text = stringResource(R.string.app_downloading, download.percent),
                    percent = download.percent,
                    announcement = stringResource(R.string.app_downloading, download.percent / 25 * 25)
                )
            }
            DownloadState.Status.SUCCESSFUL -> {
                Text(
                    text = stringResource(R.string.app_download_done),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                PrimaryButton(
                    text = stringResource(R.string.app_install),
                    onClick = viewModel::installDownloaded
                )
            }
            DownloadState.Status.INSTALLING -> {
                Text(text = stringResource(R.string.app_installing), style = MaterialTheme.typography.bodyLarge)
            }
            DownloadState.Status.FAILED -> {
                Text(
                    text = stringResource(R.string.app_download_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
                SecondaryButton(text = stringResource(com.mohamedshehata.store.core.R.string.common_retry), onClick = viewModel::startDownload)
            }
        }
    }
}

@Composable
private fun ReviewRow(review: Review) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${review.rating}/10",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = IsoTime.toDisplayDate(review.createdAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val notes = review.notes
            if (!notes.isNullOrBlank()) {
                Text(text = notes, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
