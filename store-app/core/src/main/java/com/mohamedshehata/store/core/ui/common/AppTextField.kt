package com.mohamedshehata.store.core.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.mohamedshehata.store.core.R

/**
 * حقل إدخال موحّد لقارئ الشاشة:
 * - تسمية ظاهرة دائمًا، مع علامة «اختياري» عند الحاجة.
 * - نص إرشادي داخل الحقل (placeholder) يوضّح المطلوب قبل الكتابة.
 * - نص مساعد أو رسالة خطأ أسفل الحقل، والخطأ يُعلن تلقائيًا لقارئ الشاشة
 *   عبر liveRegion، ويُعلَّم كخطأ في دلالات الحقل نفسه.
 */
@Composable
fun AppTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorText: String? = null,
    helperText: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    optional: Boolean = false
) {
    val optionalMark = stringResource(R.string.common_optional)
    val labelText = if (optional) "$label ($optionalMark)" else label
    val hint = placeholder ?: helperText

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        isError = isError,
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = if (isPassword) PasswordTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        label = {
            Text(
                text = labelText,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        placeholder = {
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        supportingText = {
            val message = errorText ?: helperText
            if (!message.isNullOrBlank()) {
                val liveModifier =
                    if (isError) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
                Text(
                    text = message,
                    modifier = liveModifier,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun PasswordTransformation(): VisualTransformation = PasswordVisualTransformation()
