package com.mohamedshehata.store.feature.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.domain.PasswordStrength
import com.mohamedshehata.store.core.domain.RegistrationDraft
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.RegField
import com.mohamedshehata.store.feature.viewmodel.RegistrationViewModel

/**
 * خطوة واحدة طويلة كما في المواصفات: كل البيانات الإجبارية والاختيارية في شاشة واحدة،
 * مقسّمة بعناوين فرعية حتى يسهل التنقل بقارئ الشاشة.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onNext: () -> Unit,
    viewModel: RegistrationViewModel = viewModel(factory = RegistrationViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val draft = state.draft

    @Composable
    fun errorFor(field: RegField): String? =
        state.fieldErrors[field]?.let { stringResource(it) }

    StoreScreen(title = stringResource(R.string.register_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.register_step_one),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )

            AppTextField(
                label = stringResource(R.string.register_name_ar),
                value = draft.fullNameAr,
                onValueChange = { value -> viewModel.update { it.copy(fullNameAr = value) } },
                isError = errorFor(RegField.NAME_AR) != null,
                errorText = errorFor(RegField.NAME_AR)
            )
            AppTextField(
                label = stringResource(R.string.register_name_en),
                value = draft.fullNameEn,
                onValueChange = { value -> viewModel.update { it.copy(fullNameEn = value) } },
                isError = errorFor(RegField.NAME_EN) != null,
                errorText = errorFor(RegField.NAME_EN)
            )
            AppTextField(
                label = stringResource(R.string.register_username),
                value = draft.username,
                onValueChange = { value -> viewModel.update { it.copy(username = value) } },
                helperText = stringResource(R.string.register_username_helper),
                isError = errorFor(RegField.USERNAME) != null,
                errorText = errorFor(RegField.USERNAME)
            )
            AppTextField(
                label = stringResource(R.string.register_password),
                value = draft.password,
                onValueChange = { value -> viewModel.update { it.copy(password = value) } },
                keyboardType = KeyboardType.Password,
                isPassword = true,
                isError = errorFor(RegField.PASSWORD) != null,
                errorText = errorFor(RegField.PASSWORD),
                helperText = stringResource(
                    com.mohamedshehata.store.core.R.string.password_strength_label,
                    stringResource(PasswordStrength.labelRes(state.passwordScore))
                )
            )
            AppTextField(
                label = stringResource(R.string.register_phone),
                value = draft.phone,
                onValueChange = { value -> viewModel.update { it.copy(phone = value) } },
                keyboardType = KeyboardType.Phone,
                isError = errorFor(RegField.PHONE) != null,
                errorText = errorFor(RegField.PHONE)
            )
            AppTextField(
                label = stringResource(R.string.register_address),
                helperText = stringResource(R.string.hint_address),
                value = draft.address,
                onValueChange = { value -> viewModel.update { it.copy(address = value) } },
                singleLine = false,
                isError = errorFor(RegField.ADDRESS) != null,
                errorText = errorFor(RegField.ADDRESS)
            )

            Text(
                text = stringResource(R.string.register_gender),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = draft.gender == RegistrationDraft.GENDER_MALE,
                    onClick = { viewModel.update { it.copy(gender = RegistrationDraft.GENDER_MALE) } },
                    label = { Text(stringResource(R.string.register_gender_male)) }
                )
                FilterChip(
                    selected = draft.gender == RegistrationDraft.GENDER_FEMALE,
                    onClick = { viewModel.update { it.copy(gender = RegistrationDraft.GENDER_FEMALE) } },
                    label = { Text(stringResource(R.string.register_gender_female)) }
                )
            }

            AppTextField(
                label = stringResource(R.string.register_age),
                value = draft.age?.toString() ?: "",
                onValueChange = { value ->
                    viewModel.update { it.copy(age = value.filter { c -> c.isDigit() }.toIntOrNull()) }
                },
                keyboardType = KeyboardType.Number,
                isError = errorFor(RegField.AGE) != null,
                errorText = errorFor(RegField.AGE)
            )
            AppTextField(
                label = stringResource(R.string.register_programming_language),
                value = draft.programmingLanguage,
                onValueChange = { value -> viewModel.update { it.copy(programmingLanguage = value) } },
                isError = errorFor(RegField.LANGUAGE) != null,
                errorText = errorFor(RegField.LANGUAGE)
            )

            Text(
                text = stringResource(R.string.register_app_types),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.register_app_types_helper),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                appTypeOptions.forEach { (key, labelRes) ->
                    val label = stringResource(labelRes)
                    FilterChip(
                        selected = key in draft.appTypes,
                        onClick = {
                            viewModel.update { current ->
                                val types = if (key in current.appTypes) current.appTypes - key
                                else current.appTypes + key
                                current.copy(appTypes = types)
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }
            errorFor(RegField.APP_TYPES)?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }

            AppTextField(
                label = stringResource(R.string.register_contact_email),
                value = draft.contactEmail,
                onValueChange = { value -> viewModel.update { it.copy(contactEmail = value) } },
                keyboardType = KeyboardType.Email,
                helperText = stringResource(R.string.register_contact_email_helper),
                isError = errorFor(RegField.CONTACT_EMAIL) != null,
                errorText = errorFor(RegField.CONTACT_EMAIL)
            )

            Text(
                text = stringResource(com.mohamedshehata.store.core.R.string.common_optional),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            AppTextField(
                label = stringResource(R.string.register_whatsapp),
                helperText = stringResource(R.string.hint_whatsapp),
                value = draft.whatsapp,
                onValueChange = { value -> viewModel.update { it.copy(whatsapp = value) } },
                keyboardType = KeyboardType.Phone,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.register_telegram),
                helperText = stringResource(R.string.hint_telegram),
                value = draft.telegram,
                onValueChange = { value -> viewModel.update { it.copy(telegram = value) } },
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.register_contact_phone),
                helperText = stringResource(R.string.hint_phone),
                value = draft.contactPhone,
                onValueChange = { value -> viewModel.update { it.copy(contactPhone = value) } },
                keyboardType = KeyboardType.Phone,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.register_website),
                helperText = stringResource(R.string.hint_url),
                value = draft.website,
                onValueChange = { value -> viewModel.update { it.copy(website = value) } },
                keyboardType = KeyboardType.Uri,
                optional = true,
                isError = errorFor(RegField.WEBSITE) != null,
                errorText = errorFor(RegField.WEBSITE)
            )
            AppTextField(
                label = stringResource(R.string.register_extra),
                helperText = stringResource(R.string.hint_extra),
                value = draft.extraNotes,
                onValueChange = { value -> viewModel.update { it.copy(extraNotes = value) } },
                singleLine = false,
                optional = true
            )

            state.error?.let { ErrorView(error = it) }

            PrimaryButton(
                text = stringResource(R.string.register_next),
                onClick = { if (viewModel.validateStepOne()) onNext() }
            )
        }
    }
}

/** أنواع التطبيقات المتاحة في التسجيل. */
private val appTypeOptions: List<Pair<String, Int>> = listOf(
    "web" to R.string.register_app_type_web,
    "android" to R.string.register_app_type_android,
    "other" to R.string.register_app_type_other
)
