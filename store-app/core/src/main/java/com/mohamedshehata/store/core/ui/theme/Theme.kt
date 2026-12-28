package com.mohamedshehata.store.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Blue400,
    onPrimary = Navy900,
    secondary = Blue300,
    onSecondary = Navy900,
    background = Navy900,
    onBackground = White,
    surface = Navy800,
    onSurface = White,
    surfaceVariant = Navy700,
    onSurfaceVariant = Grey200,
    error = Red400,
    onError = Navy900,
    outline = Grey400
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1A4FBF),
    onPrimary = White,
    secondary = Color(0xFF2B5FA8),
    onSecondary = White,
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF101828),
    surface = White,
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFE6EBF5),
    onSurfaceVariant = Color(0xFF33405A),
    error = Color(0xFFB3261E),
    onError = White,
    outline = Color(0xFF6B7A99)
)

/**
 * ثيم المتجر. الوضع الليلي هو الافتراضي (النظام داكن في الغالب)،
 * ولا نستخدم الألوان الديناميكية حتى يبقى التباين مضمونًا.
 */
@Composable
fun StoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = StoreTypography,
        content = content
    )
}
