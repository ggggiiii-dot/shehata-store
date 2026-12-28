package com.mohamedshehata.store.core.domain

import androidx.annotation.StringRes
import com.mohamedshehata.store.core.R

/**
 * مقياس قوة كلمة المرور من 0 إلى 4.
 * القاعدة الدنيا للقبول: 8 أحرف + حرف كبير + حرف صغير + رقم + رمز.
 */
object PasswordStrength {

    fun score(password: String): Int {
        if (password.isEmpty()) return 0
        var points = 0
        if (password.length >= 8) points++
        if (password.any { it.isLowerCase() } && password.any { it.isUpperCase() }) points++
        if (password.any { it.isDigit() }) points++
        if (password.any { !it.isLetterOrDigit() }) points++
        if (password.length >= 12) points = (points + 1).coerceAtMost(4)
        return points.coerceIn(0, 4)
    }

    fun isStrong(password: String): Boolean = score(password) >= 4

    @StringRes
    fun labelRes(score: Int): Int = when (score.coerceIn(0, 4)) {
        0 -> R.string.password_strength_0
        1 -> R.string.password_strength_1
        2 -> R.string.password_strength_2
        3 -> R.string.password_strength_3
        else -> R.string.password_strength_4
    }
}
