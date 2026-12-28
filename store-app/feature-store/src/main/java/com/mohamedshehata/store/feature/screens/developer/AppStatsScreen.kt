package com.mohamedshehata.store.feature.screens.developer

import com.mohamedshehata.store.core.ui.common.SmallTextButton
import com.mohamedshehata.store.core.ui.common.ConfirmDialog
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.data.model.AppVersion
import com.mohamedshehata.store.core.data.model.Review
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.core.util.IsoTime
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.AppStatsViewModel

/** إحصائيات تطبيق واحد، ومراجعاته كاملة. */
@Composable
fun AppStatsScreen(
    appId: String,
    onBack: () -> Unit,
    viewModel: AppStatsViewModel = viewModel(factory = AppStatsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(appId) { viewModel.load(appId) }

    StoreScreen(title = stringResource(R.string.app_stats_title), onBack = onBack) { padding: PaddingValues ->
        when {
            state.isLoading -> LoadingView(modifier = Modifier.padding(padding))
            state.error != null -> ErrorView(error = state.error!!, modifier = Modifier.padding(padding))
            else -> {
                val app = state.app
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    item {
                        Text(
                            text = app?.displayName.orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    item { Text(stringResource(R.string.app_stats_downloads, app?.downloadCount ?: 0L)) }
                    item {
                        Text(
                            stringResource(
                                R.string.app_stats_rating,
                                "%.1f".format(app?.ratingAvg ?: 0.0)
                            )
                        )
                    }
                    item { Text(stringResource(R.string.app_stats_reviews, app?.ratingCount ?: 0)) }
                    item {
                        Text(
                            text = stringResource(R.string.app_versions_title),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    if (state.versions.isEmpty()) {
                        item { Text(stringResource(R.string.app_versions_empty)) }
                    } else {
                        items(state.versions, key = { it.id }) { version ->
                            VersionRow(version)
                        }
                    }
                    item {
                        Text(
                            text = stringResource(R.string.app_reviews_title),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    if (state.reviews.isEmpty()) {
                        item { Text(stringResource(R.string.app_stats_reviews_empty)) }
                    } else {
                        items(state.reviews, key = { it.id }) { review ->
                            val label = stringResource(
                                R.string.blocked_review_label, review.rating, app?.displayName.orEmpty()
                            )
                            StatsReviewRow(
                                review = review,
                                isBlocked = review.userId in state.blockedIds,
                                onBlock = { viewModel.block(review.userId, label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** صف إصدار: رقمه وحالته، وسبب الرفض إن رُفض — هذا ما يراه المطوّر في تطبيقه. */
@Composable
private fun VersionRow(version: AppVersion) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.app_version_line,
                    version.versionName,
                    version.versionCode
                ),
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = versionStatusLabel(version.status), style = MaterialTheme.typography.bodyLarge)
            val reason = version.rejectionReason
            if (version.status == AppVersion.STATUS_REJECTED && reason.isNotBlank()) {
                Text(
                    text = stringResource(R.string.app_version_rejected_reason, reason),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
            val changelog = version.changelog
            if (changelog.isNotBlank()) {
                Text(text = changelog, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun versionStatusLabel(status: String): String = when (status) {
    AppVersion.STATUS_APPROVED -> stringResource(R.string.app_status_approved)
    AppVersion.STATUS_REJECTED -> stringResource(R.string.app_status_rejected)
    else -> stringResource(R.string.app_status_pending)
}

@Composable
private fun StatsReviewRow(review: Review, isBlocked: Boolean, onBlock: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        ConfirmDialog(
            title = stringResource(R.string.blocked_from_review),
            message = stringResource(R.string.blocked_from_review_confirm),
            destructive = true,
            onConfirm = {
                confirm = false
                onBlock()
            },
            onDismiss = { confirm = false }
        )
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "${review.rating}/10", style = MaterialTheme.typography.titleMedium)
            Text(
                text = IsoTime.toDisplayDate(review.createdAt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val notes = review.notes
            if (!notes.isNullOrBlank()) {
                Text(text = notes, style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                text = stringResource(R.string.blocked_user_id_value, review.userId),
                style = MaterialTheme.typography.bodySmall
            )
            if (isBlocked) {
                Text(text = stringResource(R.string.blocked_added), style = MaterialTheme.typography.bodyMedium)
            } else {
                SmallTextButton(
                    text = stringResource(R.string.blocked_from_review),
                    onClick = { confirm = true }
                )
            }
        }
    }
}
