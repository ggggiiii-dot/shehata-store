package com.mohamedshehata.store.feature.screens.developer

import com.mohamedshehata.store.core.ui.common.ProgressStatus
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.widget.Toast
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.data.repository.UploadStage
import com.mohamedshehata.store.core.domain.Categories
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.screens.visitor.formatSize
import com.mohamedshehata.store.feature.util.MediaCopier
import com.mohamedshehata.store.feature.viewmodel.UploadAppViewModel

/**
 * رفع تطبيق جديد: اختيار APK ثم بيانات التطبيق.
 * اسم الحزمة ورقم الإصدار والحجم تُقرأ من الملف وتُعرض للقراءة فقط.
 */
@Composable
fun UploadAppScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: UploadAppViewModel = viewModel(factory = UploadAppViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isReading by remember { mutableStateOf(false) }
    val draft = state.draft

    val doneMessage = stringResource(R.string.upload_sent)
    val doneContext = LocalContext.current
    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            Toast.makeText(doneContext, doneMessage, Toast.LENGTH_LONG).show()
            onDone()
        }
    }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isReading = true
                val file = withContext(Dispatchers.IO) { MediaCopier.copyToCache(context, uri, "upload.apk") }
                isReading = false
                if (file == null) Toast.makeText(context, R.string.upload_read_failed, Toast.LENGTH_LONG).show()
                else viewModel.selectApk(file)
            }
        }
    }
    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) { MediaCopier.copyToCache(context, uri, "icon.png") }
                    ?.let(viewModel::selectIcon)
            }
        }
    }
    val screenshotsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        uris.forEachIndexed { index, uri ->
            scope.launch {
                withContext(Dispatchers.IO) { MediaCopier.copyToCache(context, uri, "shot-$index-${System.nanoTime()}.png") }
                    ?.let(viewModel::addScreenshot)
            }
        }
    }

    StoreScreen(title = stringResource(R.string.upload_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecondaryButton(
                text = stringResource(R.string.upload_pick_apk),
                onClick = { apkPicker.launch("application/vnd.android.package-archive") }
            )
            if (state.apkFile == null) {
                Text(text = stringResource(R.string.upload_no_apk), style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(
                    text = stringResource(
                        R.string.upload_apk_info,
                        draft.packageName,
                        draft.versionCode,
                        draft.versionName,
                        formatSize(draft.apkSizeBytes)
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            SecondaryButton(
                text = stringResource(R.string.upload_pick_icon),
                onClick = { iconPicker.launch("image/*") }
            )
            SecondaryButton(
                text = stringResource(R.string.upload_pick_screenshots),
                onClick = { screenshotsPicker.launch("image/*") }
            )
            if (state.screenshots.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.upload_screenshots_count, state.screenshots.size),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Text(
                text = stringResource(R.string.upload_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )

            AppTextField(
                label = stringResource(R.string.upload_name_ar),
                value = draft.storeNameAr,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(storeNameAr = value)) } }
            )
            AppTextField(
                label = stringResource(R.string.upload_name_en),
                value = draft.storeNameEn,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(storeNameEn = value)) } }
            )
            AppTextField(
                label = stringResource(R.string.upload_short_desc),
                value = draft.shortDescription,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(shortDescription = value)) } },
                singleLine = false,
                maxLines = 3
            )
            AppTextField(
                label = stringResource(R.string.upload_long_desc),
                value = draft.longDescription,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(longDescription = value)) } },
                singleLine = false,
                maxLines = 8
            )
            AppTextField(
                label = stringResource(R.string.upload_category),
                value = draft.category,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(category = value)) } },
                helperText = Categories.all.joinToString("، ")
            )
            AppTextField(
                label = stringResource(R.string.upload_age_min),
                value = draft.ageMin?.toString() ?: "",
                onValueChange = { value ->
                    viewModel.update { it.copy(draft = it.draft.copy(ageMin = value.filter { c -> c.isDigit() }.toIntOrNull())) }
                },
                keyboardType = KeyboardType.Number
            )
            AppTextField(
                label = stringResource(R.string.upload_age_max),
                value = draft.ageMax?.toString() ?: "",
                onValueChange = { value ->
                    viewModel.update { it.copy(draft = it.draft.copy(ageMax = value.filter { c -> c.isDigit() }.toIntOrNull())) }
                },
                keyboardType = KeyboardType.Number
            )
            AppTextField(
                label = stringResource(R.string.upload_permissions),
                value = state.permissionsText,
                onValueChange = { value -> viewModel.update { it.copy(permissionsText = value) } },
                singleLine = false,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.upload_tags),
                value = state.tagsText,
                onValueChange = { value -> viewModel.update { it.copy(tagsText = value) } },
                singleLine = false,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.upload_privacy_url),
                value = draft.privacyPolicyUrl,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(privacyPolicyUrl = value)) } },
                keyboardType = KeyboardType.Uri,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.upload_website_url),
                value = draft.websiteUrl,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(websiteUrl = value)) } },
                keyboardType = KeyboardType.Uri,
                optional = true
            )
            AppTextField(
                label = stringResource(R.string.upload_changelog),
                helperText = stringResource(R.string.hint_changelog),
                value = draft.changelog,
                onValueChange = { value -> viewModel.update { it.copy(draft = it.draft.copy(changelog = value)) } },
                singleLine = false,
                optional = true
            )

            state.error?.let { ErrorView(error = it) }

            state.progress?.let { progress ->
                val message = when (progress.stage) {
                    UploadStage.HASHING -> stringResource(R.string.upload_progress_hashing)
                    UploadStage.UPLOADING_APK -> stringResource(R.string.upload_progress_apk, progress.percent)
                    UploadStage.UPLOADING_ICON -> stringResource(R.string.upload_progress_icon, progress.percent)
                    UploadStage.UPLOADING_SCREENSHOTS -> stringResource(R.string.upload_progress_screenshots, progress.percent)
                    UploadStage.SAVING -> stringResource(R.string.upload_progress_saving)
                    UploadStage.DONE -> stringResource(R.string.upload_sent)
                }
                val step = progress.percent / 25 * 25
                val announced = when (progress.stage) {
                    UploadStage.UPLOADING_APK -> stringResource(R.string.upload_progress_apk, step)
                    UploadStage.UPLOADING_ICON -> stringResource(R.string.upload_progress_icon, step)
                    UploadStage.UPLOADING_SCREENSHOTS -> stringResource(R.string.upload_progress_screenshots, step)
                    else -> message
                }
                ProgressStatus(message, progress.percent, announced)
            }

            if (isReading) LoadingView(message = stringResource(R.string.upload_reading_file))

            if (state.isUploading) {
                LoadingView()
            } else {
                PrimaryButton(
                    text = stringResource(R.string.upload_submit),
                    onClick = viewModel::submit,
                    enabled = state.apkFile != null
                )
            }
        }
    }
}
