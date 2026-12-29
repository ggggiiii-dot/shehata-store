package com.mohamedshehata.store.feature.screens.developer

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.util.MediaCopier
import com.mohamedshehata.store.feature.viewmodel.EditProfileViewModel

/** تعديل بيانات المطوّر. كل الحقول التي تُعرض للزوار قابلة للتعديل هنا. */
@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    viewModel: EditProfileViewModel = viewModel(factory = EditProfileViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.load() }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) { MediaCopier.copyToCache(context, uri, "avatar.png") }
                    ?.let(viewModel::uploadAvatar)
            }
        }
    }

    StoreScreen(title = stringResource(R.string.edit_profile_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) {
                LoadingView()
                return@Column
            }

            Text(
                text = stringResource(R.string.edit_profile_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )

            SecondaryButton(
                text = stringResource(R.string.edit_profile_avatar),
                onClick = { avatarPicker.launch("image/*") }
            )

            AppTextField(
                label = stringResource(R.string.register_name_ar),
                value = state.fullNameAr,
                onValueChange = { value -> viewModel.update { it.copy(fullNameAr = value) } }
            )
            AppTextField(
                label = stringResource(R.string.register_name_en),
                value = state.fullNameEn,
                onValueChange = { value -> viewModel.update { it.copy(fullNameEn = value) } }
            )
            AppTextField(
                label = stringResource(R.string.register_username),
                value = state.username,
                onValueChange = { value -> viewModel.update { it.copy(username = value) } },
                helperText = stringResource(R.string.register_username_helper)
            )
            AppTextField(
                label = stringResource(R.string.page_name_field),
                value = state.pageName,
                onValueChange = { value -> viewModel.update { it.copy(pageName = value) } }
            )
            AppTextField(
                label = stringResource(R.string.register_phone),
                value = state.phone,
                onValueChange = { value -> viewModel.update { it.copy(phone = value) } },
                keyboardType = KeyboardType.Phone
            )
            AppTextField(
                label = stringResource(R.string.register_address),
                value = state.address,
                onValueChange = { value -> viewModel.update { it.copy(address = value) } },
                singleLine = false
            )
            AppTextField(
                label = stringResource(R.string.register_contact_email),
                value = state.contactEmail,
                onValueChange = { value -> viewModel.update { it.copy(contactEmail = value) } },
                keyboardType = KeyboardType.Email
            )
            AppTextField(
                label = stringResource(R.string.register_whatsapp),
                value = state.whatsapp,
                onValueChange = { value -> viewModel.update { it.copy(whatsapp = value) } },
                keyboardType = KeyboardType.Phone,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.register_telegram),
                value = state.telegram,
                onValueChange = { value -> viewModel.update { it.copy(telegram = value) } },
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.register_contact_phone),
                value = state.contactPhone,
                onValueChange = { value -> viewModel.update { it.copy(contactPhone = value) } },
                keyboardType = KeyboardType.Phone,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.register_website),
                helperText = stringResource(R.string.hint_url),
                value = state.website,
                onValueChange = { value -> viewModel.update { it.copy(website = value) } },
                keyboardType = KeyboardType.Uri,
                optional = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = state.showPersonalData,
                        role = Role.Switch,
                        onValueChange = { checked ->
                            viewModel.update { it.copy(showPersonalData = checked) }
                        }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Switch(checked = state.showPersonalData, onCheckedChange = null)
                Column {
                    Text(
                        text = stringResource(R.string.edit_profile_privacy_toggle),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.edit_profile_privacy_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            state.error?.let { ErrorView(error = it) }
            if (state.isSaved) {
                Text(
                    text = stringResource(R.string.edit_profile_saved),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            if (state.isSaving) LoadingView() else PrimaryButton(
                text = stringResource(com.mohamedshehata.store.core.R.string.common_save),
                onClick = viewModel::save
            )
        }
    }
}
