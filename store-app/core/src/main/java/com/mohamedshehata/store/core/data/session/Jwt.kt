package com.mohamedshehata.store.core.data.session

import android.util.Base64
import org.json.JSONObject

/**
 * قراءة بسيطة لحقل exp من توكن JWT، لمعرفة وقت انتهائه قبل إرسال الطلب.
 * لا نتحقق من التوقيع هنا (الخادم هو من يتحقق)؛ الغرض تجنّب طلب محكوم عليه بالفشل.
 */
object Jwt {

    fun expiryMillis(token: String): Long {
        val parts = token.split('.')
        if (parts.size < 2) return 0L
        return try {
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
            JSONObject(payload).optLong("exp", 0L) * 1000L
        } catch (_: Exception) {
            0L
        }
    }
}
