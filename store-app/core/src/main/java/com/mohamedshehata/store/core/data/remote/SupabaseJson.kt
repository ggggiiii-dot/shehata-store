package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.json.Json

/**
 * إعداد JSON موحّد لكل الطلبات.
 * explicitNulls = false يعني أن الحقول الفارغة لا تُرسل؛
 * لتفريغ حقل اختياري في التحديث نرسل نصًا فارغًا "" بدل null.
 */
val SupabaseJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
    coerceInputValues = true
}
