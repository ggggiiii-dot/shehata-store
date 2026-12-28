package com.mohamedshehata.store.feature.screens.developer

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.util.ShareLauncher
import com.mohamedshehata.store.feature.viewmodel.DashboardViewModel

/**
 * لوحة إدارة المطوّر: كل ما يخصّه هو فقط، ومدخل «تصفح صفحات المطورين الآخرين»
 * الذي يحوّله إلى وضع الزائر.
 */
@Composable
fun DashboardScreen(
    onUpload: () -> Unit,
    onUpdate: () -> Unit,
    onMyApps: () -> Unit,
    onEditProfile: () -> Unit,
    onChangePassword: () -> Unit,
    onNotifications: () -> Unit,
    onBlocked: () -> Unit,
    onInvitations: () -> Unit,
    onBrowseDevelopers: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.isLoggedOut) { if (state.isLoggedOut) onLoggedOut() }

    StoreScreen(title = stringResource(R.string.dashboard_title)) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.dashboard_hello, state.pageName),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )

            if (state.isLoading) {
                LoadingView()
            } else if (state.error != null) {
                ErrorView(error = state.error!!, onRetry = viewModel::load)
            } else {
                Text(
                    text = stringResource(R.string.dashboard_stats_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
                Text(stringResource(R.string.dashboard_followers, state.stats.followersCount))
                Text(stringResource(R.string.dashboard_apps, state.stats.appsCount))
                Text(stringResource(R.string.dashboard_downloads, state.stats.downloadsTotal))
                Text(stringResource(R.string.dashboard_reviews, state.stats.reviewsCount))
                Text(
                    stringResource(
                        R.string.dashboard_rating,
                        "%.1f".format(state.stats.ratingAvg)
                    )
                )

                SecondaryButton(stringResource(R.string.dashboard_upload_app), onUpload)
                SecondaryButton(stringResource(R.string.dashboard_issue_update), onUpdate)
                SecondaryButton(stringResource(R.string.dashboard_my_apps), onMyApps)
                SecondaryButton(stringResource(R.string.dashboard_edit_profile), onEditProfile)
                SecondaryButton(stringResource(R.string.dashboard_change_password), onChangePassword)
                SecondaryButton(stringResource(R.string.dashboard_notifications), onNotifications)
                SecondaryButton(stringResource(R.string.dashboard_blocked), onBlocked)
                SecondaryButton(stringResource(R.string.dashboard_invitations), onInvitations)
                SecondaryButton(
                    text = stringResource(R.string.dashboard_share_page),
                    onClick = {
                        ShareLauncher.share(
                            context = context,
                            title = state.pageName,
                            text = context.getString(
                                R.string.share_page_text,
                                state.pageName,
                                AppConfig.pageUrl(state.username)
                            )
                        )
                    }
                )
                SecondaryButton(
                    text = stringResource(R.string.dashboard_browse_developers),
                    onClick = onBrowseDevelopers
                )
                Text(
                    text = stringResource(R.string.dashboard_browse_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SecondaryButton(
                    text = stringResource(R.string.dashboard_logout),
                    onClick = viewModel::logout
                )
            }
        }
    }
}
