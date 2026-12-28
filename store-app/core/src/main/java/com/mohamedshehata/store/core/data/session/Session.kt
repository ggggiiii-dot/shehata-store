package com.mohamedshehata.store.core.data.session

/**
 * جلسة المستخدم الحالية.
 * developer = مطوّر مسجّل، visitor = زائر بجلسة مجهولة (بلا بريد أو كلمة مرور)، admin = محمد.
 */
data class Session(
    val userId: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    val role: String = ROLE_VISITOR,
    val isAnonymous: Boolean = true
) {
    fun isExpiring(nowMillis: Long = System.currentTimeMillis(), marginMillis: Long = 60_000): Boolean =
        expiresAtMillis - nowMillis <= marginMillis

    val isDeveloper: Boolean get() = role == ROLE_DEVELOPER || role == ROLE_ADMIN
    val isAdmin: Boolean get() = role == ROLE_ADMIN

    companion object {
        const val ROLE_VISITOR = "visitor"
        const val ROLE_DEVELOPER = "developer"
        const val ROLE_ADMIN = "admin"
    }
}
