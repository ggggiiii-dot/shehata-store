package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** جسم طلب التحقق من توفر اسم المستخدم (دالة username_available في قاعدة البيانات). */
@Serializable
data class UsernameCheck(
    @SerialName("p_username") val username: String
)
