package com.mohamedshehata.store.feature.screens.visitor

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.data.model.Developer
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.DevelopersViewModel

/** كل صفحات المطوّرين، مع بحث بالاسم أو باسم المستخدم. */
@Composable
fun DevelopersListScreen(
    onBack: (() -> Unit)?,
    onOpenDeveloper: (String) -> Unit,
    viewModel: DevelopersViewModel = viewModel(factory = DevelopersViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StoreScreen(title = stringResource(R.string.developers_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppTextField(
                label = stringResource(com.mohamedshehata.store.core.R.string.common_search),
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                keyboardType = KeyboardType.Text,
                helperText = stringResource(R.string.developers_search_hint)
            )
            PrimaryButton(text = stringResource(com.mohamedshehata.store.core.R.string.common_search), onClick = viewModel::load)

            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(error = state.error!!, onRetry = viewModel::load)
                state.developers.isEmpty() -> EmptyView(message = stringResource(R.string.developers_empty))
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.developers, key = { it.id }) { developer ->
                        DeveloperRow(developer = developer, onClick = { onOpenDeveloper(developer.username) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperRow(developer: Developer, onClick: () -> Unit) {
    val description = stringResource(R.string.developer_apps_count, developer.appsCount)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${developer.displayName}. $description" },
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = developer.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "@${developer.username}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
