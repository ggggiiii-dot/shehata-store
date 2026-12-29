package com.mohamedshehata.store.admin.screens.developers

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.admin.R
import com.mohamedshehata.store.admin.viewmodel.AdminDevelopersViewModel
import com.mohamedshehata.store.core.data.remote.ProfileRow
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen

/** كل صفحات المطوّرين، مع إحصائيات كل صفحة وإمكانية الحظر. */
@Composable
fun AdminDevelopersScreen(
    onBack: () -> Unit,
    viewModel: AdminDevelopersViewModel = viewModel(factory = AdminDevelopersViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.load() }

    StoreScreen(title = stringResource(R.string.admin_developers_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppTextField(
                label = stringResource(R.string.admin_developers_search),
                helperText = stringResource(R.string.hint_search),
                value = state.query,
                onValueChange = viewModel::onQueryChange
            )

            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(error = state.error!!, onRetry = viewModel::load)
                state.filtered.isEmpty() -> EmptyView(message = stringResource(R.string.admin_developers_empty))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.filtered, key = { it.id }) { row ->
                        DeveloperCard(
                            row = row,
                            stats = state.stats[row.id],
                            onToggleBan = { viewModel.setBanned(row.id, row.status != "banned") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperCard(
    row: ProfileRow,
    stats: com.mohamedshehata.store.core.data.model.DeveloperStats?,
    onToggleBan: () -> Unit
) {
    val banned = row.status == "banned"
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = row.pageName ?: row.fullNameAr,
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = "@${row.username}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(
                    R.string.admin_developer_status,
                    if (banned) stringResource(R.string.admin_developer_banned)
                    else stringResource(R.string.admin_developer_active)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (banned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(text = row.contactEmail.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            if (stats != null) {
                Text(stringResource(R.string.admin_developer_apps, stats.appsCount))
                Text(stringResource(R.string.admin_developer_downloads, stats.downloadsTotal))
                Text(
                    stringResource(
                        R.string.admin_developer_rating,
                        "%.1f".format(stats.ratingAvg)
                    )
                )
            }
            SecondaryButton(
                text = if (banned) stringResource(R.string.admin_developer_unban)
                else stringResource(R.string.admin_developer_ban),
                onClick = onToggleBan
            )
        }
    }
}
