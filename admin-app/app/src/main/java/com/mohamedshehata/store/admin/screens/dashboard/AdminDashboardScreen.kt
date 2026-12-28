package com.mohamedshehata.store.admin.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.mohamedshehata.store.admin.R
import com.mohamedshehata.store.admin.viewmodel.AdminDashboardViewModel
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen

/** لوحة الإدارة: أرقام المتجر، ثم كل أدوات التحكم. */
@Composable
fun AdminDashboardScreen(
    onOpenPending: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenDevelopers: () -> Unit,
    onOpenStore: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: AdminDashboardViewModel = viewModel(factory = AdminDashboardViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.isLoggedOut) { if (state.isLoggedOut) onLoggedOut() }

    StoreScreen(title = stringResource(R.string.admin_dashboard_title)) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.admin_stats_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )

            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(error = state.error!!, onRetry = viewModel::load)
                else -> {
                    val stats = state.stats
                    Text(stringResource(R.string.admin_stats_developers, stats.developersCount))
                    Text(stringResource(R.string.admin_stats_apps, stats.appsCount))
                    Text(stringResource(R.string.admin_stats_pending, stats.pendingAppsCount))
                    Text(stringResource(R.string.admin_stats_downloads, stats.downloadsTotal))
                    Text(stringResource(R.string.admin_stats_reviews, stats.reviewsCount))
                    Text(stringResource(R.string.admin_stats_reports, stats.openReportsCount))
                    Text(stringResource(R.string.admin_stats_installs, stats.installsCount))

                    SecondaryButton(
                        text = stringResource(R.string.admin_open_pending),
                        onClick = onOpenPending
                    )
                    SecondaryButton(
                        text = stringResource(R.string.admin_open_reports),
                        onClick = onOpenReports
                    )
                    SecondaryButton(
                        text = stringResource(R.string.admin_open_developers),
                        onClick = onOpenDevelopers
                    )
                    SecondaryButton(
                        text = stringResource(R.string.admin_open_store),
                        onClick = onOpenStore
                    )
                    Text(
                        text = stringResource(R.string.admin_open_store_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SecondaryButton(
                        text = stringResource(R.string.admin_refresh),
                        onClick = viewModel::load
                    )
                    SecondaryButton(
                        text = stringResource(R.string.admin_logout),
                        onClick = viewModel::logout
                    )
                }
            }
        }
    }
}
