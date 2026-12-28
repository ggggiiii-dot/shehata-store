package com.mohamedshehata.store.feature.navigation

import android.net.Uri

/**
 * تحويل رابط وارد إلى مسار داخلي.
 * ندعم شكلين:
 *   shehata-store://app/<appId>        و shehata-store://page/<username>
 *   https://<host>/<repo>/a/<appId>    و https://<host>/<repo>/p/<username>
 */
object DeepLinkParser {

    private val SAFE_ID = Regex("^[A-Za-z0-9_-]{1,64}$")

    fun routeFor(uri: Uri?): String? {
        if (uri == null) return null
        return when (uri.scheme?.lowercase()) {
            "shehata-store" -> customSchemeRoute(uri)
            "https", "http" -> httpsRoute(uri)
            else -> null
        }
    }

    private fun customSchemeRoute(uri: Uri): String? {
        val first = uri.pathSegments.firstOrNull() ?: return null
        if (!SAFE_ID.matches(first)) return null
        return when (uri.host?.lowercase()) {
            "app" -> StoreRoutes.appDetails(first)
            "page" -> StoreRoutes.developerPage(
                first,
                uri.getQueryParameter(StoreRoutes.ARG_INVITE)?.takeIf { SAFE_ID.matches(it) }
            )
            else -> null
        }
    }

    private fun httpsRoute(uri: Uri): String? {
        val segments = uri.pathSegments
        val markerIndex = segments.indexOfFirst { it == "a" || it == "p" }
        if (markerIndex == -1 || segments.size <= markerIndex + 1) return null
        val id = segments[markerIndex + 1]
        if (!SAFE_ID.matches(id)) return null
        return if (segments[markerIndex] == "a") StoreRoutes.appDetails(id)
        else StoreRoutes.developerPage(id)
    }
}
