package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.model.Developer
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.ProfileRow
import com.mohamedshehata.store.core.data.remote.ProfileStatusUpdate
import com.mohamedshehata.store.core.data.remote.ProfileUpdate
import com.mohamedshehata.store.core.data.remote.StorageUploader
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.domain.RegistrationDraft
import com.mohamedshehata.store.core.domain.Validation
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * الملف الشخصي للمطوّر، وصفحاته العامة.
 * القراءة العامة لا تحتاج تسجيل دخول؛ التعديل يحتاج جلسة صاحب الملف.
 */
class ProfileRepository(
    private val api: ApiClient,
    private val auth: AuthRepository,
    private val storage: StorageUploader,
    private val sessionManager: SessionManager
) {

    /** ملفي الكامل. يحدّث دور الجلسة لو تغيّر في قاعدة البيانات. */
    suspend fun loadMyProfile(): AppResult<ProfileRow> {
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        val result = safeApiCall { api.profilesApi.myProfile(idFilter = "eq.$userId").firstOrNull() }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val row = result.data
                    ?: return AppResult.Failure(StoreError.Validation(R.string.error_profile_missing))
                val role = if (row.role == "admin") Session.ROLE_ADMIN else Session.ROLE_DEVELOPER
                sessionManager.updateRole(role)
                sessionManager.setDisplayName(row.pageName ?: row.fullNameAr)
                AppResult.Success(row)
            }
        }
    }

    /** إنشاء الملف بعد نجاح تسجيل Auth. */
    suspend fun registerProfile(draft: RegistrationDraft): AppResult<ProfileRow> {
        val token = auth.requireValidToken()
        if (token is AppResult.Failure) return token
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        val insert = draft.toInsert(userId, nowIso())
        val result = safeApiCall { api.profilesApi.createProfile(insert).firstOrNull() }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val row = result.data ?: return AppResult.Failure(StoreError.Unknown())
                sessionManager.updateRole(Session.ROLE_DEVELOPER)
                sessionManager.setDisplayName(draft.resolvedPageName)
                AppResult.Success(row)
            }
        }
    }

    suspend fun updateProfile(update: ProfileUpdate): AppResult<ProfileRow> {
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        val result = safeApiCall { api.profilesApi.updateProfile("eq.$userId", update).firstOrNull() }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val row = result.data ?: return AppResult.Failure(StoreError.Unknown())
                sessionManager.setDisplayName(row.pageName ?: row.fullNameAr)
                AppResult.Success(row)
            }
        }
    }

    /** التحقق من توفر اسم المستخدم قبل إنشاء الحساب. */
    suspend fun isUsernameAvailable(username: String): AppResult<Boolean> = safeApiCall {
        api.profilesApi.usernameAvailable(
            com.mohamedshehata.store.core.data.remote.UsernameCheck(Validation.normalizeUsername(username))
        )
    }

    /** كل صفحات المطوّرين، مع بحث اختياري بالاسم أو اسم المستخدم. */
    suspend fun publicDevelopers(
        query: String = "",
        limit: Int = 50,
        offset: Int = 0
    ): AppResult<List<Developer>> = safeApiCall {
        api.profilesApi.publicDevelopers(
            limit = limit,
            offset = offset,
            searchFilter = searchFilter(query)
        )
    }

    suspend fun developerByUsername(username: String): AppResult<Developer?> = safeApiCall {
        api.profilesApi.publicDevelopers(
            limit = 1,
            usernameFilter = "eq.${username.trim().lowercase()}"
        ).firstOrNull()
    }

    suspend fun developerById(id: String): AppResult<Developer?> = safeApiCall {
        api.profilesApi.publicDevelopers(limit = 1, idFilter = "eq.$id").firstOrNull()
    }

    /** رفع صورة رمزية ثم حفظ رابطها في الملف الشخصي. */
    suspend fun uploadAvatar(file: java.io.File): AppResult<String> {
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        val path = "$userId/avatar-${System.currentTimeMillis()}.png"
        val upload = storage.uploadPublic(
            bucket = "avatars",
            path = path,
            file = file,
            contentType = "image/png"
        )
        if (upload is AppResult.Failure) return upload
        val url = (upload as AppResult.Success).data
        val saved = updateAvatarUrl(url)
        return when (saved) {
            is AppResult.Failure -> saved
            is AppResult.Success -> AppResult.Success(url)
        }
    }

    /** كل الملفات الشخصية (للأدمن فقط؛ RLS هي التي تسمح). */
    suspend fun allProfiles(limit: Int = 200): AppResult<List<ProfileRow>> = safeApiCall {
        api.profilesApi.allProfiles(limit = limit)
    }

    /** تغيير حالة حساب مطوّر: active / banned / suspended (للأدمن فقط). */
    suspend fun setStatus(userId: String, status: String): AppResult<Unit> = safeApiCall {
        api.profilesApi.adminUpdateStatus("eq.$userId", ProfileStatusUpdate(status))
        Unit
    }

    /** تحديث الصورة الرمزية بعد رفعها إلى مخزن avatars. */
    suspend fun updateAvatarUrl(url: String): AppResult<ProfileRow> =
        updateProfile(ProfileUpdate(avatarUrl = url))

    private fun searchFilter(query: String): String? {
        val q = query.trim()
        if (q.isBlank()) return null
        val pattern = "*${q.replace("*", "")}*"
        // صيغة PostgREST للفصل المنطقي: or=(cond1,cond2,...)
        return "(page_name.ilike.$pattern,full_name_ar.ilike.$pattern," +
            "full_name_en.ilike.$pattern,username.ilike.$pattern)"
    }

    private fun nowIso(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }
}
