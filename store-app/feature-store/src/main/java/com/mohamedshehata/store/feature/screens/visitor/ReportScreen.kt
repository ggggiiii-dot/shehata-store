package com.mohamedshehata.store.feature.screens.visitor

import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.AppTextField
import com.mohamedshehata.store.core.ui.common.ErrorView
import com.mohamedshehata.store.core.ui.common.LoadingView
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.ReportViewModel

/** الإبلاغ عن صفحة: سبب جاهز + تفاصيل، ويصل الإبلاغ إلى الأدمن. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    username: String,
    onBack: () -> Unit,
    onSent: () -> Unit,
    viewModel: ReportViewModel = viewModel(factory = ReportViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(username) { viewModel.resolve(username) }

    val doneMessage = stringResource(R.string.report_sent)
    val doneContext = LocalContext.current
    LaunchedEffect(state.isSent) {
        if (state.isSent) {
            Toast.makeText(doneContext, doneMessage, Toast.LENGTH_LONG).show()
            onSent()
        }
    }

    StoreScreen(title = stringResource(R.string.report_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.report_reason_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reasonRes ->
                    val label = stringResource(reasonRes)
                    FilterChip(
                        selected = state.reason == label,
                        onClick = { viewModel.onReasonChange(label) },
                        label = { Text(label) }
                    )
                }
            }
            AppTextField(
                label = stringResource(R.string.report_details_label),
                helperText = stringResource(R.string.hint_details),
                value = state.details,
                onValueChange = viewModel::onDetailsChange,
                singleLine = false,
                optional = true
            )
            state.error?.let { ErrorView(error = it) }
            if (state.isSaving) LoadingView() else PrimaryButton(
                text = stringResource(R.string.report_submit),
                onClick = viewModel::submit,
                enabled = state.reason.isNotBlank()
            )
        }
    }
}

/** أسباب الإبلاغ الجاهزة، بنفس الترتيب في كل الشاشات. */
private val reasons = listOf(
    R.string.report_reason_spam,
    R.string.report_reason_malware,
    R.string.report_reason_fake,
    R.string.report_reason_copyright,
    R.string.report_reason_other
)
