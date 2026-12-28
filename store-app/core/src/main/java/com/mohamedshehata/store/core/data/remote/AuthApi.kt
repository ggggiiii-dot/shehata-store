package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.AuthResponse
import com.mohamedshehata.store.core.data.model.AuthUser
import com.mohamedshehata.store.core.data.model.PasswordLoginRequest
import com.mohamedshehata.store.core.data.model.RefreshTokenRequest
import com.mohamedshehata.store.core.data.model.SignUpRequest
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

/** جسم تغيير كلمة المرور. */
@kotlinx.serialization.Serializable
data class PasswordUpdate(val password: String)

/** نقاط Supabase Auth (GoTrue) التي يستخدمها التطبيق. */
interface AuthApi {

    /** تسجيل مطوّر جديد بالبريد وكلمة المرور. */
    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: SignUpRequest): AuthResponse

    /** تسجيل دخول بكلمة مرور. */
    @POST("auth/v1/token?grant_type=password")
    suspend fun login(@Body body: PasswordLoginRequest): AuthResponse

    /** تجديد التوكن بتوكن التحديث. */
    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refresh(@Body body: RefreshTokenRequest): AuthResponse

    /** جلسة زائر مجهولة: تُستخدم حتى يستطيع الزائر التقييم والمتابعة بلا تسجيل. */
    @POST("auth/v1/signup")
    suspend fun signInAnonymously(@Body body: JsonObject): AuthResponse

    /** تغيير كلمة المرور للمستخدم الحالي (يحتاج توكنًا صالحًا). */
    @PUT("auth/v1/user")
    suspend fun updatePassword(@Body body: PasswordUpdate): AuthUser

    /** بيانات المستخدم الحالي (للتحقق من صلاحية التوكن). */
    @GET("auth/v1/user")
    suspend fun me(): AuthUser
}
