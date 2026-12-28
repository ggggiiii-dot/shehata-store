package com.mohamedshehata.store.core.error

import androidx.annotation.StringRes
import com.mohamedshehata.store.core.R
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * خطأ موحّد في التطبيق. كل خطأ يحمل معرّف رسالة عربية واحدة،
 * والسبب التقني محفوظ للمطوّر فقط ولا يُعرض للمستخدم.
 */
sealed class StoreError(
    @StringRes val messageRes: Int,
    val cause: Throwable? = null
) {
    class Network(cause: Throwable? = null) : StoreError(R.string.error_network, cause)
    class Timeout(cause: Throwable? = null) : StoreError(R.string.error_timeout, cause)
    class Unauthorized(cause: Throwable? = null) : StoreError(R.string.error_unauthorized, cause)
    class Forbidden(cause: Throwable? = null) : StoreError(R.string.error_forbidden, cause)
    class NotFound(cause: Throwable? = null) : StoreError(R.string.error_not_found, cause)
    class Conflict(cause: Throwable? = null) : StoreError(R.string.error_conflict, cause)
    class RateLimited(cause: Throwable? = null) : StoreError(R.string.error_rate_limited, cause)
    class Server(val statusCode: Int, cause: Throwable? = null) : StoreError(R.string.error_server, cause)
    class Validation(@StringRes messageRes: Int) : StoreError(messageRes)
    class Upload(cause: Throwable? = null) : StoreError(R.string.error_upload_failed, cause)
    class Unknown(cause: Throwable? = null) : StoreError(R.string.error_unknown, cause)

    companion object {
        /** يحوّل استثناءً تقنيًا إلى خطأ معروف، بلا كشف تفاصيله للمستخدم. */
        fun from(error: Throwable): StoreError = when (error) {
            is StoreErrorException -> error.error
            is SocketTimeoutException -> Timeout(error)
            is UnknownHostException -> Network(error)
            is IOException -> Network(error)
            is HttpException -> fromHttp(error)
            else -> Unknown(error)
        }

        private fun fromHttp(exception: HttpException): StoreError {
            val code = exception.code()
            return when (code) {
                401 -> Unauthorized(exception)
                403 -> Forbidden(exception)
                404 -> NotFound(exception)
                409 -> Conflict(exception)
                429 -> RateLimited(exception)
                in 500..599 -> Server(code, exception)
                else -> Unknown(exception)
            }
        }
    }
}

/** غلاف يسمح برمي StoreError داخل try/catch. */
class StoreErrorException(val error: StoreError) : Exception(error.messageRes.toString(), error.cause)
