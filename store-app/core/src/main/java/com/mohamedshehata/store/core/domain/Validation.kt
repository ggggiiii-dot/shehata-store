package com.mohamedshehata.store.core.domain

/**
 * قواعد التحقق من المدخلات في مكان واحد.
 * نفس القواعد مطبقة أيضًا في قاعدة البيانات (constraints)، فالتحقق هنا للتجربة السريعة فقط.
 */
object Validation {

    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")
    private val USERNAME = Regex("^[a-z0-9_]{3,24}$")
    private val PHONE = Regex("^\\+?[0-9]{7,15}$")
    private val URL = Regex("^https?://[^\\s]+\\.[^\\s]+$")

    /** اسم المستخدم: حروف إنجليزية صغيرة وأرقام وشرطة سفلية، من 3 إلى 24. */
    fun isValidUsername(value: String): Boolean = USERNAME.matches(value.trim())

    fun normalizeUsername(value: String): String = value.trim().lowercase().replace(" ", "_")

    fun isValidEmail(value: String): Boolean = EMAIL.matches(value.trim())

    fun isValidPhone(value: String): Boolean = PHONE.matches(value.trim())

    /** رابط صالح أو فارغ (الحقول الاختيارية). */
    fun isValidUrlOrEmpty(value: String): Boolean = value.isBlank() || URL.matches(value.trim())

    /** العمر: أي عمر مقبول كما في المواصفات، مع رفض القيم غير المنطقية. */
    fun isValidAge(age: Int?): Boolean = age != null && age in 1..120

    fun isValidName(value: String): Boolean = value.trim().length >= 2

    fun isValidPageName(value: String): Boolean = value.trim().length in 2..40
}
