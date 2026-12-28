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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.CopyField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.util.ShareLauncher
import com.mohamedshehata.store.feature.viewmodel.InvitationsViewModel

/** دعوات الصفحة: كل دعوة برابطها وعدد استخداماتها. */
@Composable
fun InvitationsScreen(
    onBack: () -> Unit,
    viewModel: InvitationsViewModel = viewModel(factory = InvitationsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val invitationsTitle = stringResource(R.string.invitations_title)

    LaunchedEffect(Unit) { viewModel.load() }

    StoreScreen(title = stringResource(R.string.invitations_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(text = stringResource(R.string.invitations_create), onClick = viewModel::create)
            state.error?.let { ErrorView(error = it) }
            if (state.isLoading) LoadingView()

            if (state.invitations.isEmpty()) {
                Text(text = stringResource(R.string.invitations_empty), style = MaterialTheme.typography.bodyLarge)
            } else {
                state.invitations.forEach { invitation ->
                    val link = viewModel.linkFor(invitation)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CopyField(label = stringResource(R.string.invitations_link), value = link)
                            Text(
                                text = stringResource(
                                    R.string.invitations_uses,
                                    invitation.uses,
                                    invitation.maxUses
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            SecondaryButton(
                                text = stringResource(R.string.invitations_share),
                                onClick = {
                                    ShareLauncher.share(
                                        context = context,
                                        title = invitationsTitle,
                                        text = link
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
