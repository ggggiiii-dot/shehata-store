package com.mohamedshehata.store.feature.screens.auth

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mohamedshehata.store.core.ui.common.PrimaryButton
import com.mohamedshehata.store.core.ui.common.SecondaryButton
import com.mohamedshehata.store.core.ui.common.StoreScreen
import com.mohamedshehata.store.feature.R

/**
 * أول شاشة: «انت داخل هنا ليه؟» بزرّين فقط.
 * الزائر يدخل فورًا بلا تسجيل، والمطوّر يذهب إلى الدخول أو التسجيل.
 */
@Composable
fun RoleScreen(
    onVisitor: () -> Unit,
    onDeveloper: () -> Unit
) {
    StoreScreen(title = stringResource(R.string.role_title)) { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.role_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.role_visitor_description),
                style = MaterialTheme.typography.bodyLarge
            )
            PrimaryButton(
                text = stringResource(R.string.role_visitor),
                onClick = onVisitor,
                contentDescription = stringResource(R.string.role_visitor_description)
            )
            Text(
                text = stringResource(R.string.role_developer_description),
                style = MaterialTheme.typography.bodyLarge
            )
            SecondaryButton(
                text = stringResource(R.string.role_developer),
                onClick = onDeveloper
            )
        }
    }
}
