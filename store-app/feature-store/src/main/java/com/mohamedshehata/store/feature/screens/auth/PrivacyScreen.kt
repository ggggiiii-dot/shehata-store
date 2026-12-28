package com.mohamedshehata.store.feature.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.RegistrationViewModel

/**
 * بيان الخصوصية إجباري قبل إنشاء الحساب، ويعرض للمطوّر ما سيظهر للزوار من بياناته
 * (كل شيء ما عدا كلمة المرور).
 */
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    onCreated: () -> Unit,
    viewModel: RegistrationViewModel = viewModel(factory = RegistrationViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val draft = state.draft

    LaunchedEffect(state.isCreated) {
        if (state.isCreated) onCreated()
    }

    StoreScreen(title = stringResource(R.string.privacy_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.privacy_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.privacy_body),
                style = MaterialTheme.typography.bodyLarge
            )

            Text(
                text = stringResource(R.string.developer_info_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.privacy_public_preview),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PublicDataRow(stringResource(R.string.developer_label_age), draft.age?.toString().orEmpty())
            PublicDataRow(stringResource(R.string.developer_label_gender), genderLabel(draft.gender))
            PublicDataRow(stringResource(R.string.developer_label_address), draft.address)
            PublicDataRow(stringResource(R.string.developer_label_contact_email), draft.contactEmail)
            PublicDataRow(stringResource(R.string.developer_label_whatsapp), draft.whatsapp)
            PublicDataRow(stringResource(R.string.developer_label_telegram), draft.telegram)
            PublicDataRow(stringResource(R.string.developer_label_phone), draft.contactPhone)
            PublicDataRow(stringResource(R.string.developer_label_website), draft.website)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = draft.privacyAccepted,
                        role = Role.Checkbox,
                        onValueChange = { checked -> viewModel.update { it.copy(privacyAccepted = checked) } }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(checked = draft.privacyAccepted, onCheckedChange = null)
                Text(text = stringResource(R.string.privacy_consent), style = MaterialTheme.typography.bodyLarge)
            }

            state.error?.let { ErrorView(error = it) }

            if (state.isLoading) {
                LoadingView()
            } else {
                PrimaryButton(
                    text = stringResource(R.string.register_finish),
                    onClick = viewModel::submit,
                    enabled = draft.privacyAccepted && draft.termsAccepted
                )
            }
        }
    }
}

@Composable
private fun PublicDataRow(label: String, value: String) {
    if (value.isBlank()) return
    Text(text = "$label: $value", style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun genderLabel(gender: String): String = when (gender) {
    "male" -> stringResource(R.string.register_gender_male)
    "female" -> stringResource(R.string.register_gender_female)
    else -> ""
}
