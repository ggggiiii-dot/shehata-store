package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.AppScreenshot
import com.mohamedshehata.store.core.data.model.StoreApp
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * قراءة وكتابة التطبيقات.
 * public_apps: المتاح للجميع (المنشور فقط).
 * apps: الجدول الأصلي (المطوّر يرى تطبيقاته، والأدمن يرى الكل — بحسب RLS).
 */
interface AppsApi {

    @GET("rest/v1/public_apps")
    suspend fun listPublic(
        @Query("select") select: String = "*",
        @Query("developer_id") developerIdFilter: String? = null,
        @Query("or") searchFilter: String? = null,
        @Query("category") categoryFilter: String? = null,
        @Query("order") order: String = "published_at.desc",
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): List<StoreApp>

    @GET("rest/v1/public_apps")
    suspend fun publicAppById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): List<StoreApp>

    @GET("rest/v1/apps")
    suspend fun listApps(
        @Query("select") select: String = "*",
        @Query("developer_id") developerIdFilter: String? = null,
        @Query("status") statusFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): List<StoreApp>

    @GET("rest/v1/apps")
    suspend fun appById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): List<StoreApp>

    @POST("rest/v1/apps")
    suspend fun create(
        @Body body: AppInsert,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<StoreApp>

    @PATCH("rest/v1/apps")
    suspend fun update(
        @Query("id") idFilter: String,
        @Body body: AppUpdate,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<StoreApp>

    @DELETE("rest/v1/apps")
    suspend fun delete(@Query("id") idFilter: String)

    @GET("rest/v1/app_screenshots")
    suspend fun screenshots(
        @Query("app_id") appIdFilter: String,
        @Query("order") order: String = "position.asc"
    ): List<AppScreenshot>

    @POST("rest/v1/app_screenshots")
    suspend fun addScreenshots(
        @Body body: List<AppScreenshotInsert>,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @DELETE("rest/v1/app_screenshots")
    suspend fun deleteScreenshots(@Query("app_id") appIdFilter: String)

    /** تسجيل تنزيل: يزيد العدّاد عبر trigger في قاعدة البيانات. */
    @POST("rest/v1/app_downloads")
    suspend fun recordDownload(
        @Body body: DownloadInsert,
        @Header("Prefer") prefer: String = "return=minimal"
    )
}
