package com.mohamedshehata.store.feature.navigation

/**
 * كل مسارات التنقل في مكان واحد. لا نكتب نص المسار داخل الشاشات،
 * حتى لا يتغيّر مسار في مكان ويبقى قديمًا في مكان آخر.
 */
object StoreRoutes {

    const val ROLE = "role"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val REGISTER_PAGE_NAME = "register/page-name"
    const val REGISTER_AI = "register/ai"
    const val REGISTER_PRIVACY = "register/privacy"

    const val DASHBOARD = "developer/dashboard"
    const val EDIT_PROFILE = "developer/edit-profile"
    const val CHANGE_PASSWORD = "developer/change-password"
    const val MY_APPS = "developer/apps"
    const val UPLOAD_APP = "developer/upload"
    const val UPDATE_APP = "developer/update"
    const val BLOCKED_USERS = "developer/blocked"
    const val INVITATIONS = "developer/invitations"
    const val NOTIFICATIONS = "developer/notifications"

    const val DEVELOPERS = "developers"
    const val APP_SEARCH = "apps"

    /** مسار صفحة مطوّر: developers/{username} */
    const val DEVELOPER_PAGE = "developers/{username}?invite={invite}"
    const val DEVELOPER_INFO = "developers/{username}/info"
    const val REPORT_PAGE = "developers/{username}/report"

    /** مسار صفحة تطبيق: apps/{appId} */
    const val APP_DETAILS = "apps/{appId}"
    const val APP_REVIEW = "apps/{appId}/review"
    const val APP_STATS = "developer/apps/{appId}/stats"

    const val ARG_USERNAME = "username"
    const val ARG_APP_ID = "appId"
    const val ARG_INVITE = "invite"
    const val ARG_DEVELOPER_ID = "developerId"

    fun developerPage(username: String, invite: String? = null) =
        "developers/$username" + if (invite == null) "" else "?invite=$invite"
    fun developerInfo(username: String) = "developers/$username/info"
    fun reportPage(username: String) = "developers/$username/report"
    fun appDetails(appId: String) = "apps/$appId"
    fun appReview(appId: String) = "apps/$appId/review"
    fun appStats(appId: String) = "developer/apps/$appId/stats"
}
