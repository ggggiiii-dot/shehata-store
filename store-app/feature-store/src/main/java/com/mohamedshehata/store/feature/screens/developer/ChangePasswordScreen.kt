package com.mohamedshehata.store.feature.screens.developer

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.domain.PasswordStrength
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.ChangePasswordViewModel

/** تغيير كلمة المرور: مؤشر قوة، وتأكيد، ثم حفظ في Supabase Auth. */
@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    viewModel: ChangePasswordViewModel = viewModel(factory = ChangePasswordViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StoreScreen(title = stringResource(R.string.change_password_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppTextField(
                label = stringResource(R.string.change_password_new),
                helperText = stringResource(R.string.hint_password),
                value = state.newPassword,
                onValueChange = viewModel::onNewPasswordChange,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                helperText = stringResource(
                    com.mohamedshehata.store.core.R.string.password_strength_label,
                    stringResource(PasswordStrength.labelRes(state.score))
                )
            )
            AppTextField(
                label = stringResource(R.string.change_password_confirm),
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChange,
                keyboardType = KeyboardType.Password,
                isPassword = true
            )
            state.error?.let { ErrorView(error = it) }
            if (state.isDone) {
                Text(
                    text = stringResource(R.string.change_password_done),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (state.isSaving) LoadingView() else PrimaryButton(
                text = stringResource(R.string.change_password_submit),
                onClick = viewModel::submit
            )
        }
    }
}
