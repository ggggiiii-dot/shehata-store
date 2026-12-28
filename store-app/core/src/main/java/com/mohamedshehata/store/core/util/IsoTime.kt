package com.mohamedshehata.store.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** تحويل بين وقت الجهاز وصيغة ISO التي تستخدمها قاعدة البيانات (UTC). */
object IsoTime {

    private fun formatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    fun nowIso(): String = formatter().format(Date())

    fun epochToIso(epochMillis: Long): String = formatter().format(Date(epochMillis))

    fun isoToEpoch(iso: String?): Long = try {
        if (iso.isNullOrBlank()) 0L else formatter().parse(iso)?.time ?: 0L
    } catch (_: Exception) {
        0L
    }

    /** عرض عربي مختصر للتاريخ في القوائم. */
    fun toDisplayDate(iso: String?): String {
        val epoch = isoToEpoch(iso)
        if (epoch == 0L) return ""
        return SimpleDateFormat("d MMM yyyy", Locale("ar")).format(Date(epoch))
    }
}
