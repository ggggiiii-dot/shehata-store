package com.mohamedshehata.store.feature.screens.visitor

import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.mohamedshehata.store.core.ui.common.RatingSelector
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R
import com.mohamedshehata.store.feature.viewmodel.ReviewViewModel

/** شاشة كتابة المراجعة. */
@Composable
fun ReviewScreen(
    appId: String,
    onBack: () -> Unit,
    onSent: () -> Unit,
    viewModel: ReviewViewModel = viewModel(factory = ReviewViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val doneMessage = stringResource(R.string.review_sent)
    val doneContext = LocalContext.current
    LaunchedEffect(state.isSent) {
        if (state.isSent) {
            Toast.makeText(doneContext, doneMessage, Toast.LENGTH_LONG).show()
            onSent()
        }
    }

    StoreScreen(title = stringResource(R.string.review_title), onBack = onBack) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.review_rating_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            RatingSelector(selected = state.rating, onSelect = viewModel::onRatingChange)
            Text(
                text = if (state.rating == 0) "لم تختر تقييمًا بعد" else "اخترت ${state.rating} من 10",
                style = MaterialTheme.typography.bodyLarge
            )
            AppTextField(
                label = stringResource(R.string.review_notes_label),
                helperText = stringResource(R.string.hint_review_notes),
                value = state.notes,
                onValueChange = viewModel::onNotesChange,
                singleLine = false,
                optional = true
            )
            state.error?.let { ErrorView(error = it) }
            if (state.isSaving) LoadingView() else PrimaryButton(
                text = stringResource(R.string.review_submit),
                onClick = { viewModel.submit(appId) }
            )
        }
    }
}
