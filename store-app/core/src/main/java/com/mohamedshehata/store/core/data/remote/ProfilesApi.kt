package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.Developer
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/** جدول profiles (خاص) والعرض public_developers (عام). */
interface ProfilesApi {

    /** ملفي الشخصي الكامل (للمطوّر نفسه أو للأدمن). */
    @GET("rest/v1/profiles")
    suspend fun myProfile(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): List<ProfileRow>

    /** إنشاء الملف بعد تسجيل Auth. */
    @POST("rest/v1/profiles")
    suspend fun createProfile(
        @Body body: ProfileInsert,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<ProfileRow>

    /** تعديل حقول محددة في ملفي. */
    @PATCH("rest/v1/profiles")
    suspend fun updateProfile(
        @Query("id") idFilter: String,
        @Body body: ProfileUpdate,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<ProfileRow>

    /** كل الملفات الشخصية — للأدمن فقط (RLS تمنع غيره). */
    @GET("rest/v1/profiles")
    suspend fun allProfiles(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 200
    ): List<ProfileRow>

    /** تعديل حالة الحساب (حظر/تفعيل) — للأدمن فقط. */
    @PATCH("rest/v1/profiles")
    suspend fun adminUpdateStatus(
        @Query("id") idFilter: String,
        @Body body: ProfileStatusUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    /**
     * هل اسم المستخدم متاح؟ دالة في قاعدة البيانات تفحص الجدول كله
     * (بما فيه الحسابات غير الظاهرة)، وليس العرض العام فقط.
     */
    @POST("rest/v1/rpc/username_available")
    suspend fun usernameAvailable(@Body body: UsernameCheck): Boolean

    /** صفحات المطوّرين العامة: بحث بالاسم أو اسم المستخدم. */
    @GET("rest/v1/public_developers")
    suspend fun publicDevelopers(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("or") searchFilter: String? = null,
        @Query("username") usernameFilter: String? = null,
        @Query("id") idFilter: String? = null
    ): List<Developer>
}

/** جسم تعديل حالة الحساب. */
@Serializable
data class ProfileStatusUpdate(val status: String)
