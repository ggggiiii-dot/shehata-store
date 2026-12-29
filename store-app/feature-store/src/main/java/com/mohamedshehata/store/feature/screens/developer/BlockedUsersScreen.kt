package com.mohamedshehata.store.feature.screens.developer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SmallTextButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.BlockedUsersViewModel

/** قائمة المحظورين من صفحتي، وإضافة حظر جديد بمعرّف المستخدم. */
@Composable
fun BlockedUsersScreen(
    onBack: () -> Unit,
    viewModel: BlockedUsersViewModel = viewModel(factory = BlockedUsersViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.load() }

    StoreScreen(title = stringResource(R.string.blocked_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.blocked_add),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            AppTextField(
                label = stringResource(R.string.blocked_user_id_label),
                helperText = stringResource(R.string.hint_user_id),
                value = state.userId,
                onValueChange = viewModel::onUserIdChange
            )
            AppTextField(
                label = stringResource(R.string.blocked_label_label),
                helperText = stringResource(R.string.hint_label),
                value = state.label,
                onValueChange = viewModel::onLabelChange,
                optional = true
            )
            PrimaryButton(text = stringResource(R.string.blocked_add), onClick = viewModel::block)

            state.error?.let { ErrorView(error = it) }
            if (state.isLoading) LoadingView()

            if (state.blocked.isEmpty()) {
                Text(text = stringResource(R.string.blocked_empty), style = MaterialTheme.typography.bodyLarge)
            } else {
                state.blocked.forEach { user ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = user.label?.ifBlank { user.blockedUserId } ?: user.blockedUserId,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(text = user.blockedUserId, style = MaterialTheme.typography.bodyMedium)
                            SmallTextButton(
                                text = stringResource(R.string.blocked_remove),
                                onClick = { viewModel.unblock(user.blockedUserId) }
                            )
                        }
                    }
                }
            }
        }
    }
}
