package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.error.SupabaseErrorMapper
import com.mohamedshehata.store.core.result.AppResult
import retrofit2.HttpException

/**
 * غلاف واحد لكل نداء شبكة: يحوّل أي استثناء إلى AppResult.Failure برسالة عربية.
 * كل المستودعات تستخدمه، فلا تتكرر معالجة الأخطاء في كل دالة.
 */
internal suspend fun <T> safeApiCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (error: kotlin.coroutines.cancellation.CancellationException) {
    throw error
} catch (error: HttpException) {
    AppResult.Failure(SupabaseErrorMapper.map(error))
} catch (error: Exception) {
    AppResult.Failure(StoreError.from(error))
}
