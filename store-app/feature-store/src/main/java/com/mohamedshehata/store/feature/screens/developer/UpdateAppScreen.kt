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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.data.repository.UploadStage
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.EmptyView
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.util.MediaCopier
import com.mohamedshehata.store.feature.viewmodel.UpdateAppViewModel

/** إصدار تحديث لتطبيق منشور، مع التحقق من اسم الحزمة قبل الرفع. */
@Composable
fun UpdateAppScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: UpdateAppViewModel = viewModel(factory = UpdateAppViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isReading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load() }
    val doneMessage = stringResource(R.string.update_sent)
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
                val file = withContext(Dispatchers.IO) { MediaCopier.copyToCache(context, uri, "update.apk") }
                isReading = false
                if (file == null) Toast.makeText(context, R.string.upload_read_failed, Toast.LENGTH_LONG).show()
                else viewModel.selectApk(file)
            }
        }
    }
    StoreScreen(title = stringResource(R.string.update_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.isLoading -> LoadingView()
                state.apps.isEmpty() -> EmptyView(message = stringResource(R.string.update_no_apps))
                else -> {
                    Text(
                        text = stringResource(R.string.update_choose_app),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                    state.apps.forEach { app ->
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = state.selectedApp?.id == app.id,
                                    role = Role.RadioButton,
                                    onClick = { viewModel.selectApp(app) }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(selected = state.selectedApp?.id == app.id, onClick = null)
                            Text(
                                text = "${app.displayName} — " +
                                    stringResource(
                                        R.string.update_current_version,
                                        app.versionName,
                                        app.versionCode
                                    ),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            val selected = state.selectedApp
            if (selected != null) {
                SecondaryButton(
                    text = stringResource(R.string.update_pick_apk),
                    onClick = { apkPicker.launch("application/vnd.android.package-archive") }
                )
                if (state.apkFile != null) {
                    Text(
                        text = stringResource(
                            R.string.update_new_version,
                            state.draft.versionName,
                            state.draft.versionCode
                        ),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                AppTextField(
                    label = stringResource(R.string.upload_changelog),
                    helperText = stringResource(R.string.hint_changelog),
                    value = state.draft.changelog,
                    onValueChange = viewModel::onChangelogChange,
                    singleLine = false,
                    optional = true
                )
            }

            state.error?.let { ErrorView(error = it) }

            state.progress?.let { progress ->
                val message = when (progress.stage) {
                    UploadStage.HASHING -> stringResource(R.string.upload_progress_hashing)
                    UploadStage.UPLOADING_APK -> stringResource(R.string.upload_progress_apk, progress.percent)
                    UploadStage.UPLOADING_ICON -> stringResource(R.string.upload_progress_icon, progress.percent)
                    UploadStage.UPLOADING_SCREENSHOTS -> stringResource(R.string.upload_progress_screenshots, progress.percent)
                    UploadStage.SAVING -> stringResource(R.string.upload_progress_saving)
                    UploadStage.DONE -> stringResource(R.string.update_sent)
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
                    text = stringResource(R.string.update_submit),
                    onClick = viewModel::submit,
                    enabled = state.selectedApp != null && state.apkFile != null
                )
            }
        }
    }
}
