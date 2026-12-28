package com.mohamedshehata.store.core.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * اختيار التقييم من 1 إلى 10 كأزرار منفصلة.
 * اخترنا أزرارًا لا شريط تمرير: قارئ الشاشة يقرأ كل رقم بوضوح،
 * ولا يحتاج المستخدم إلى سحب دقيق على شاشة.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RatingSelector(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    max: Int = 10
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        (1..max).forEach { value ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = {
                    Text(text = value.toString(), style = MaterialTheme.typography.labelLarge)
                },
                modifier = Modifier.semantics {
                    contentDescription = "تقييم $value من $max"
                }
            )
        }
    }
}
