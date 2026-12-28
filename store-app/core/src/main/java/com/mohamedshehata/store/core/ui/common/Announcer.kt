package com.mohamedshehata.store.core.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * إعلان لقارئ الشاشة: يُستخدم بعد أي إجراء يغيّر الحالة (تم النسخ، تم الحفظ…)
 * حتى يعرف المستخدم الكفيف ما حدث دون أن يبحث عنه.
 */
@Composable
fun rememberAnnouncer(): (String) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { message -> view.announceForAccessibility(message) }
    }
}
