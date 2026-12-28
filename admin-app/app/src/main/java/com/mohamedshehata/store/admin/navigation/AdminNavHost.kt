package com.mohamedshehata.store.admin.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mohamedshehata.store.admin.screens.dashboard.AdminDashboardScreen
import com.mohamedshehata.store.admin.screens.developers.AdminDevelopersScreen
import com.mohamedshehata.store.admin.screens.login.AdminLoginScreen
import com.mohamedshehata.store.admin.screens.pending.AdminPendingAppsScreen
import com.mohamedshehata.store.admin.screens.reports.AdminReportsScreen
import com.mohamedshehata.store.feature.navigation.StoreNavHost

/**
 * تنقل تطبيق الإدارة. مسار «فتح المتجر» يستضيف StoreNavHost كاملًا،
 * فيعمل تطبيق الإدارة كتطبيق المتجر بالكامل بلا تكرار كود.
 */
@Composable
fun AdminNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = AdminRoutes.LOGIN) {

        composable(AdminRoutes.LOGIN) {
            AdminLoginScreen(
                onLoggedIn = {
                    navController.navigate(AdminRoutes.DASHBOARD) {
                        popUpTo(AdminRoutes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(AdminRoutes.DASHBOARD) {
            AdminDashboardScreen(
                onOpenPending = { navController.navigate(AdminRoutes.PENDING) },
                onOpenReports = { navController.navigate(AdminRoutes.REPORTS) },
                onOpenDevelopers = { navController.navigate(AdminRoutes.DEVELOPERS) },
                onOpenStore = { navController.navigate(AdminRoutes.STORE) },
                onLoggedOut = {
                    navController.navigate(AdminRoutes.LOGIN) {
                        popUpTo(AdminRoutes.DASHBOARD) { inclusive = true }
                    }
                }
            )
        }

        composable(AdminRoutes.PENDING) {
            AdminPendingAppsScreen(onBack = { navController.popBackStack() })
        }

        composable(AdminRoutes.REPORTS) {
            AdminReportsScreen(onBack = { navController.popBackStack() })
        }

        composable(AdminRoutes.DEVELOPERS) {
            AdminDevelopersScreen(onBack = { navController.popBackStack() })
        }

        composable(AdminRoutes.STORE) {
            StoreNavHost()
        }
    }
}
