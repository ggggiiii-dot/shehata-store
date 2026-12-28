package com.mohamedshehata.store.core.data.repository

/** مراحل رفع تطبيق، تُعرض للمستخدم بنسبة مئوية ووصف عربي واضح. */
data class UploadProgress(
    val stage: UploadStage,
    val percent: Int
)

enum class UploadStage {
    HASHING,
    UPLOADING_APK,
    UPLOADING_ICON,
    UPLOADING_SCREENSHOTS,
    SAVING,
    DONE
}
