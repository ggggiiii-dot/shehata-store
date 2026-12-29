package com.mohamedshehata.store.core.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.error.StoreError

/** نص عربي لأي خطأ، بلا أي تفاصيل تقنية. */
@Composable
fun errorMessage(error: StoreError): String = stringResource(error.messageRes)

@Composable
fun LoadingView(modifier: Modifier = Modifier, message: String? = null) {
    val loading = stringResource(R.string.common_loading)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
            .semantics {
                contentDescription = message ?: loading
                liveRegion = LiveRegionMode.Polite
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text(text = message ?: loading, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun ErrorView(
    error: StoreError,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val message = errorMessage(error)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
        )
        if (onRetry != null) {
            SecondaryButton(text = stringResource(R.string.common_retry), onClick = onRetry)
        }
    }
}

@Composable
fun EmptyView(modifier: Modifier = Modifier, message: String = stringResource(R.string.common_empty)) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    )
}
