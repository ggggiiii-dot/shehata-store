package com.mohamedshehata.store.core.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** نسبة تقدّم يعلنها قارئ الشاشة كل 25 بالمئة فقط حتى لا يزعج. */
@Composable
fun ProgressStatus(text: String, percent: Int, announcement: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.semantics {
            contentDescription = announcement
            liveRegion = LiveRegionMode.Polite
        }
    )
    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
}
