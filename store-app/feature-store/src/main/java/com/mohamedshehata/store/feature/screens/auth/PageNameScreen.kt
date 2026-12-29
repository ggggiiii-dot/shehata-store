package com.mohamedshehata.store.feature.screens.auth

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.RegField
import com.mohamedshehata.store.feature.viewmodel.RegistrationViewModel

/** اسم صفحة تطبيقات المطوّر، أو اسم المستخدم إن تُرك فارغًا. */
@Composable
fun PageNameScreen(
    onBack: () -> Unit,
    onNext: () -> Unit,
    viewModel: RegistrationViewModel = viewModel(factory = RegistrationViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StoreScreen(title = stringResource(R.string.page_name_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.page_name_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
            AppTextField(
                label = stringResource(R.string.page_name_field),
                value = state.draft.pageName,
                onValueChange = { value -> viewModel.update { it.copy(pageName = value) } },
                helperText = stringResource(R.string.page_name_helper),
                isError = state.fieldErrors[RegField.PAGE_NAME] != null,
                errorText = state.fieldErrors[RegField.PAGE_NAME]?.let { stringResource(it) }
            )
            Text(
                text = state.draft.resolvedPageName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PrimaryButton(
                text = stringResource(com.mohamedshehata.store.core.R.string.common_next),
                onClick = { if (viewModel.validatePageName()) onNext() }
            )
        }
    }
}
