package com.mohamedshehata.store.feature.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.RegistrationViewModel

/**
 * السؤال الأخير قبل إنشاء الحساب: مبرمج كامل أم مستخدم للـ AI؟
 * مع نص الشروط بصياغة عربية فصحى، وموافقة صريحة إجبارية.
 */
@Composable
fun AiDeclarationScreen(
    onBack: () -> Unit,
    onNext: () -> Unit,
    viewModel: RegistrationViewModel = viewModel(factory = RegistrationViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val draft = state.draft

    StoreScreen(title = stringResource(R.string.ai_question_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.ai_question_text),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )

            AnswerOption(
                label = stringResource(R.string.ai_answer_full),
                selected = draft.isFullProgrammer,
                onSelect = { viewModel.update { it.copy(isFullProgrammer = true) } }
            )
            AnswerOption(
                label = stringResource(R.string.ai_answer_assisted),
                selected = !draft.isFullProgrammer,
                onSelect = { viewModel.update { it.copy(isFullProgrammer = false) } }
            )

            Text(
                text = stringResource(R.string.ai_terms_body),
                style = MaterialTheme.typography.bodyLarge
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = draft.termsAccepted,
                        role = Role.Checkbox,
                        onValueChange = { checked -> viewModel.update { it.copy(termsAccepted = checked) } }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(checked = draft.termsAccepted, onCheckedChange = null)
                Text(text = stringResource(R.string.terms_consent), style = MaterialTheme.typography.bodyLarge)
            }

            PrimaryButton(
                text = stringResource(com.mohamedshehata.store.core.R.string.common_next),
                onClick = onNext,
                enabled = draft.termsAccepted
            )
        }
    }
}

@Composable
private fun AnswerOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
