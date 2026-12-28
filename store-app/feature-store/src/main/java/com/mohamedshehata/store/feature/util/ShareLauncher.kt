package com.mohamedshehata.store.feature.util

import android.content.Context
import android.content.Intent

/** يفتح اختيار تطبيق المشاركة بنص جاهز. */
object ShareLauncher {

    fun share(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
