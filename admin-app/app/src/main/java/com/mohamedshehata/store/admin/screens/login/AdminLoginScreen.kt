package com.mohamedshehata.store.admin.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.admin.R
import com.mohamedshehata.store.admin.viewmodel.AdminLoginViewModel
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen

/**
 * دخول الإدارة: حقلان فقط، المعرّف وكلمة المرور.
 * لا يوجد بريد إلكتروني ظاهر للمستخدم، ولا أي قيمة محفوظة في التطبيق.
 */
@Composable
fun AdminLoginScreen(
    onLoggedIn: () -> Unit,
    viewModel: AdminLoginViewModel = viewModel(factory = AdminLoginViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isAdmin) { if (state.isAdmin) onLoggedIn() }

    StoreScreen(title = stringResource(R.string.admin_login_title)) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.admin_login_hint),
                style = MaterialTheme.typography.bodyLarge
            )
            AppTextField(
                label = stringResource(R.string.admin_login_id_label),
                helperText = stringResource(R.string.admin_login_id_hint),
                placeholder = stringResource(R.string.admin_login_id_hint),
                value = state.idCode,
                onValueChange = viewModel::onIdCodeChange,
                keyboardType = KeyboardType.Number
            )
            AppTextField(
                label = stringResource(com.mohamedshehata.store.feature.R.string.login_password),
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                keyboardType = KeyboardType.Password,
                isPassword = true
            )
            state.error?.let { ErrorView(error = it) }
            if (state.isLoading) {
                LoadingView()
            } else {
                PrimaryButton(
                    text = stringResource(R.string.admin_login_submit),
                    onClick = viewModel::login
                )
            }
        }
    }
}
