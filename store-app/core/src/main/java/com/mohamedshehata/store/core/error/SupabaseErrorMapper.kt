package com.mohamedshehata.store.core.error

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import com.mohamedshehata.store.core.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/** شكل جسم الخطأ الذي يعيده Supabase (PostgREST / GoTrue). */
@Serializable
data class SupabaseErrorBody(
    val code: String? = null,
    val message: String? = null,
    val details: String? = null,
    val hint: String? = null,
    val error: String? = null,
    val error_description: String? = null,
    val msg: String? = null
)

/**
 * يحوّل خطأ Supabase إلى StoreError برسالة عربية مفهومة.
 * لا نعرض رسالة الخادم الإنجليزية للمستخدم أبدًا.
 */
object SupabaseErrorMapper {

    private val json = Json { ignoreUnknownKeys = true }

    fun map(exception: HttpException): StoreError {
        val body = readBody(exception)
        val code = body?.code
        val text = (body?.message ?: body?.error_description ?: body?.msg ?: "").lowercase()

        // أكواد Postgres
        when (code) {
            "23505" -> return when {
                text.contains("username") -> StoreError.Validation(R.string.error_username_taken)
                text.contains("email") -> StoreError.Validation(R.string.error_email_taken)
                text.contains("reviews") -> StoreError.Validation(R.string.error_review_already_exists)
                else -> StoreError.Conflict(exception)
            }
            "23514", "23502", "22P02" -> return StoreError.Validation(R.string.error_validation_generic)
            "42501" -> return StoreError.Forbidden(exception)
            "PGRST301", "PGRST302" -> return StoreError.Unauthorized(exception)
        }

        // أخطاء GoTrue (المصادقة)
        if (text.contains("invalid login credentials")) {
            return StoreError.Validation(R.string.error_wrong_credentials)
        }
        if (text.contains("user already registered") || text.contains("already been registered")) {
            return StoreError.Validation(R.string.error_email_taken)
        }
        if (text.contains("password") && text.contains("least")) {
            return StoreError.Validation(R.string.error_password_weak)
        }
        if (text.contains("invalid format") || text.contains("invalid email")) {
            return StoreError.Validation(R.string.error_email_invalid)
        }
        if (text.contains("rate limit") || text.contains("too many")) {
            return StoreError.RateLimited(exception)
        }
        if (text.contains("anonymous sign-ins are disabled")) {
            return StoreError.Forbidden(exception)
        }

        return StoreError.from(exception)
    }

    private fun readBody(exception: HttpException): SupabaseErrorBody? = try {
        val raw = exception.response()?.errorBody()?.string()
        if (raw.isNullOrBlank()) null else {
            // خدمة المصادقة ترسل code رقمًا وPostgres يرسله نصًا، فنقرأ الاثنين
            val fields = json.parseToJsonElement(raw).jsonObject
            fun text(name: String) = (fields[name] as? JsonPrimitive)?.contentOrNull
            SupabaseErrorBody(
                code = text("code"),
                message = text("message"),
                error_description = text("error_description"),
                msg = text("msg")
            )
        }
    } catch (_: Exception) {
        null
    }
}
