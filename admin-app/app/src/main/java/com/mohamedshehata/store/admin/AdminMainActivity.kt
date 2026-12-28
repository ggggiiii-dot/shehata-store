package com.mohamedshehata.store.admin

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.mohamedshehata.store.core.ui.theme.StoreTheme
import com.mohamedshehata.store.admin.navigation.AdminNavHost

/** شاشة واحدة تستضيف تنقل تطبيق الإدارة (بما فيه المتجر المدمج). */
class AdminMainActivity : ComponentActivity() {

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            StoreTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AdminNavHost()
                }
            }
        }
    }
}
