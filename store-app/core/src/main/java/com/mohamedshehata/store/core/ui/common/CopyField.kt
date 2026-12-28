package com.mohamedshehata.store.core.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.mohamedshehata.store.core.R

/**
 * صف بيانات قابل للنسخ: زر «نسخ» + ضغطة طويلة على القيمة تنسخ أيضًا.
 * يُستخدم في صفحة معلومات المطوّر لكل حقل معروض.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CopyField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    if (value.isBlank()) return
    val clipboard = LocalClipboardManager.current
    val announce = rememberAnnouncer()
    val copiedText = stringResource(R.string.common_copied)
    val copyLabel = stringResource(R.string.common_copy)
    val hint = stringResource(R.string.common_copy_hint)

    fun copy() {
        clipboard.setText(AnnotatedString(value))
        announce("$copiedText: $label")
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .combinedClickable(onClick = {}, onLongClick = { copy() })
                    .semantics {
                        contentDescription = "$label: $value. $hint"
                    }
            ) {
                Text(text = label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            SmallTextButton(
                text = copyLabel,
                onClick = { copy() },
                modifier = Modifier.semantics {
                    contentDescription = "$copyLabel $label"
                }
            )
        }
    }
}
