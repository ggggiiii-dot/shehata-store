package com.mohamedshehata.store.feature.screens.visitor

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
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
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.util.ShareLauncher
import com.mohamedshehata.store.feature.viewmodel.DeveloperPageViewModel

/**
 * صفحة المطوّر كما يراها الزائر: اسم الصفحة، تطبيقاتها، وزر معلومات صاحب الصفحة،
 * ومشاركة الرابط والإبلاغ، والمتابعة (لتصل إشعارات التحديث).
 */
@Composable
fun DeveloperPageScreen(
    username: String,
    invite: String?,
    onBack: () -> Unit,
    onOpenInfo: () -> Unit,
    onReport: () -> Unit,
    onOpenApp: (String) -> Unit,
    viewModel: DeveloperPageViewModel = viewModel(factory = DeveloperPageViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(username, invite) { viewModel.load(username, invite) }

    val title = state.developer?.displayName ?: stringResource(R.string.developer_page_title)

    StoreScreen(title = title, onBack = onBack) { padding: PaddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() }
                    )
                    state.developer?.let { developer ->
                        Text(
                            text = "@${developer.username}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.developer_followers, developer.followersCount),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.developer_apps_count, developer.appsCount),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    state.message?.let { result ->
                        Text(
                            text = stringResource(
                                when (result) {
                                    "ok" -> R.string.invite_accepted
                                    "already" -> R.string.invite_already
                                    "own" -> R.string.invite_own
                                    else -> R.string.invite_invalid
                                }
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    SecondaryButton(
                        text = stringResource(R.string.developer_info_button),
                        onClick = onOpenInfo
                    )
                    SecondaryButton(
                        text = if (state.isFollowing) stringResource(R.string.developer_unfollow)
                        else stringResource(R.string.developer_follow),
                        onClick = viewModel::toggleFollow,
                        enabled = !state.isFollowBusy && state.developer != null
                    )
                    SecondaryButton(
                        text = stringResource(R.string.developer_share_page),
                        onClick = {
                            val name = state.developer?.displayName ?: username
                            ShareLauncher.share(
                                context = context,
                                title = name,
                                text = context.getString(
                                    R.string.share_page_text,
                                    name,
                                    AppConfig.pageUrl(username)
                                )
                            )
                        }
                    )
                    SecondaryButton(
                        text = stringResource(R.string.developer_report_page),
                        onClick = onReport
                    )
                    Text(
                        text = stringResource(R.string.developer_apps_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }

            when {
                state.isLoading -> item { LoadingView() }
                state.error != null -> item { ErrorView(error = state.error!!) }
                state.apps.isEmpty() -> item { EmptyView() }
                else -> items(state.apps, key = { it.id }) { app ->
                    PublishedAppRow(app = app, onClick = { onOpenApp(app.id) })
                }
            }
        }
    }
}

/** صف تطبيق في صفحة المطوّر: الاسم، وصف قصير، الحجم، وعدد التنزيلات. */
@Composable
private fun PublishedAppRow(app: StoreApp, onClick: () -> Unit) {
    val sizeText = formatSize(app.apkSizeBytes)
    val description = stringResource(R.string.app_size, sizeText)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${app.displayName}. ${app.shortDescription}. $description" },
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = app.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = app.shortDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = description, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.app_downloads, app.downloadCount),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** تحويل الحجم إلى نص عربي مقروء (كيلوبايت أو ميجابايت). */
fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "غير معروف"
    val kb = bytes / 1024.0
    return if (kb < 1024) "%.0f كيلوبايت".format(kb) else "%.1f ميجابايت".format(kb / 1024.0)
}
