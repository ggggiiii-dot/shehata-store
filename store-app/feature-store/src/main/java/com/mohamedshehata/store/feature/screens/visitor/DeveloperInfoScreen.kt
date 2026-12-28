package com.mohamedshehata.store.feature.screens.visitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.CopyField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.DeveloperInfoViewModel

/**
 * «معلومات حول صاحب الصفحة»: كل بيانات المطوّر المسجّلة ما عدا كلمة المرور،
 * كل حقل له زر نسخ وضغطة طويلة تنسخ. زر الرجوع يرجع خطوة واحدة فقط.
 */
@Composable
fun DeveloperInfoScreen(
    username: String,
    onBack: () -> Unit,
    viewModel: DeveloperInfoViewModel = viewModel(factory = DeveloperInfoViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(username) { viewModel.load(username) }

    StoreScreen(title = stringResource(R.string.developer_info_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val developer = state.developer
            when {
                state.isLoading -> LoadingView()
                state.error != null -> ErrorView(error = state.error!!)
                developer == null -> LoadingView()
                else -> {
                    CopyField(label = stringResource(R.string.page_name_field), value = developer.pageName)
                    CopyField(label = stringResource(R.string.developer_label_username), value = developer.username)
                    CopyField(label = stringResource(R.string.register_name_ar), value = developer.fullNameAr)
                    CopyField(label = stringResource(R.string.register_name_en), value = developer.fullNameEn)
                    CopyField(
                        label = stringResource(R.string.developer_label_age),
                        value = developer.age?.toString().orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_gender),
                        value = when (developer.gender) {
                            "male" -> stringResource(R.string.register_gender_male)
                            "female" -> stringResource(R.string.register_gender_female)
                            else -> ""
                        }
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_address),
                        value = developer.address.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_contact_email),
                        value = developer.contactEmail.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_whatsapp),
                        value = developer.whatsapp.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_telegram),
                        value = developer.telegram.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_phone),
                        value = developer.contactPhone.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_website),
                        value = developer.website.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_language),
                        value = developer.programmingLanguage.orEmpty()
                    )
                    CopyField(
                        label = stringResource(R.string.developer_label_app_types),
                        value = developer.appTypes.joinToString(", ")
                    )
                }
            }
        }
    }
}
