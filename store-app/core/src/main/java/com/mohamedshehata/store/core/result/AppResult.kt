package com.mohamedshehata.store.core.result

import com.mohamedshehata.store.core.error.StoreError

/**
 * نتيجة أي عملية قد تفشل. نستخدمها بدل رمي الاستثناءات إلى الواجهة،
 * حتى تعرض الواجهة رسالة عربية واضحة دائمًا.
 */
sealed interface AppResult<out T> {

    data class Success<T>(val data: T) : AppResult<T>

    data class Failure(val error: StoreError) : AppResult<Nothing>
}

/** يحوّل النجاح إلى قيمة أخرى، ويمرّر الفشل كما هو. */
inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data

fun <T> AppResult<T>.errorOrNull(): StoreError? = (this as? AppResult.Failure)?.error

/** ينفّذ كتلة ويغلّف أي استثناء في Failure عبر محوّل الأخطاء. */
inline fun <T> runCatchingResult(transform: () -> T): AppResult<T> = try {
    AppResult.Success(transform())
} catch (error: Exception) {
    AppResult.Failure(StoreError.from(error))
}
