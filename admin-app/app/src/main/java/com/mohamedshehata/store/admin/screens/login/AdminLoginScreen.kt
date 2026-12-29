package com.mohamedshehata.store.admin.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = stringResource(R.string.admin_login_hint), style = MaterialTheme.typography.bodyLarge)
            AppTextField(
                label = stringResource(com.mohamedshehata.store.feature.R.string.login_email),
                helperText = stringResource(R.string.hint_email),
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                keyboardType = KeyboardType.Email
            )
            AppTextField(
                label = stringResource(com.mohamedshehata.store.feature.R.string.login_password),
                helperText = stringResource(R.string.hint_password),
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                keyboardType = KeyboardType.Password,
                isPassword = true
            )
            state.error?.let { ErrorView(error = it) }
            if (state.isLoading) LoadingView() else PrimaryButton(
                text = stringResource(com.mohamedshehata.store.feature.R.string.login_submit),
                onClick = viewModel::login
            )
        }
    }
}
