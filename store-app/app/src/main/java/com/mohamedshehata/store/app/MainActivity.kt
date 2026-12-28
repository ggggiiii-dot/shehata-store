package com.mohamedshehata.store.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import com.mohamedshehata.store.core.ui.theme.StoreTheme
import com.mohamedshehata.store.feature.navigation.DeepLinkParser
import com.mohamedshehata.store.feature.navigation.StoreNavHost

/**
 * الشاشة الوحيدة في التطبيق: تستضيف التنقل بين كل الشاشات.
 * تتعامل أيضًا مع الروابط العميقة (صفحة مطوّر أو تطبيق) وتطلب إذن الإشعارات.
 */
class MainActivity : ComponentActivity() {

    private var startRoute by mutableStateOf<String?>(null)

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* الرفض لا يمنع أي وظيفة أخرى في التطبيق */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startRoute = DeepLinkParser.routeFor(intent?.data)
        askNotificationPermission()

        setContent {
            StoreTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StoreNavHost(startRoute = startRoute)
                }
            }
        }
    }

    /** التطبيق singleTop: الرابط الجديد يصل هنا بدل إنشاء نسخة ثانية. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = DeepLinkParser.routeFor(intent.data)
        if (route != null) startRoute = route
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
