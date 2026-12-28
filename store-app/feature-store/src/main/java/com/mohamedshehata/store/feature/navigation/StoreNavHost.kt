package com.mohamedshehata.store.feature.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import com.mohamedshehata.store.feature.viewmodel.RegistrationViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mohamedshehata.store.feature.screens.auth.AiDeclarationScreen
import com.mohamedshehata.store.feature.screens.auth.LoginScreen
import com.mohamedshehata.store.feature.screens.auth.PageNameScreen
import com.mohamedshehata.store.feature.screens.auth.PrivacyScreen
import com.mohamedshehata.store.feature.screens.auth.RegisterScreen
import com.mohamedshehata.store.feature.screens.auth.RoleScreen
import com.mohamedshehata.store.feature.screens.developer.AppStatsScreen
import com.mohamedshehata.store.feature.screens.developer.BlockedUsersScreen
import com.mohamedshehata.store.feature.screens.developer.ChangePasswordScreen
import com.mohamedshehata.store.feature.screens.developer.DashboardScreen
import com.mohamedshehata.store.feature.screens.developer.EditProfileScreen
import com.mohamedshehata.store.feature.screens.developer.InvitationsScreen
import com.mohamedshehata.store.feature.screens.developer.MyAppsScreen
import com.mohamedshehata.store.feature.screens.developer.NotificationsScreen
import com.mohamedshehata.store.feature.screens.developer.UpdateAppScreen
import com.mohamedshehata.store.feature.screens.developer.UploadAppScreen
import com.mohamedshehata.store.feature.screens.visitor.AppDetailsScreen
import com.mohamedshehata.store.feature.screens.visitor.DeveloperInfoScreen
import com.mohamedshehata.store.feature.screens.visitor.DeveloperPageScreen
import com.mohamedshehata.store.feature.screens.visitor.DevelopersListScreen
import com.mohamedshehata.store.feature.screens.visitor.ReportScreen
import com.mohamedshehata.store.feature.screens.visitor.ReviewScreen

/**
 * خريطة التنقل كاملة في ملف واحد، وكل شاشة تستقبل انتقالاتها كمعاملات.
 * هذا يجعل مراجعة المسارات سهلة: كل الانتقالات مرئية هنا فقط.
 */
@Composable
fun StoreNavHost(
    navController: NavHostController = rememberNavController(),
    startRoute: String? = null
) {
    LaunchedEffect(startRoute) {
        if (!startRoute.isNullOrBlank()) navController.navigate(startRoute)
    }

    NavHost(navController = navController, startDestination = StoreRoutes.ROLE) {

        composable(StoreRoutes.ROLE) {
            RoleScreen(
                onVisitor = { navController.navigate(StoreRoutes.DEVELOPERS) },
                onDeveloper = { navController.navigate(StoreRoutes.LOGIN) }
            )
        }

        composable(StoreRoutes.LOGIN) {
            LoginScreen(
                onBack = { navController.popBackStack() },
                onLoggedIn = {
                    navController.navigate(StoreRoutes.DASHBOARD) {
                        popUpTo(StoreRoutes.ROLE)
                    }
                },
                onRegister = { navController.navigate(StoreRoutes.REGISTER) }
            )
        }

        composable(StoreRoutes.REGISTER) { entry ->
            RegisterScreen(
                viewModel = registrationViewModel(navController, entry),
                onBack = { navController.popBackStack() },
                onNext = { navController.navigate(StoreRoutes.REGISTER_PAGE_NAME) }
            )
        }
        composable(StoreRoutes.REGISTER_PAGE_NAME) { entry ->
            PageNameScreen(
                viewModel = registrationViewModel(navController, entry),
                onBack = { navController.popBackStack() },
                onNext = { navController.navigate(StoreRoutes.REGISTER_AI) }
            )
        }
        composable(StoreRoutes.REGISTER_AI) { entry ->
            AiDeclarationScreen(
                viewModel = registrationViewModel(navController, entry),
                onBack = { navController.popBackStack() },
                onNext = { navController.navigate(StoreRoutes.REGISTER_PRIVACY) }
            )
        }
        composable(StoreRoutes.REGISTER_PRIVACY) { entry ->
            PrivacyScreen(
                viewModel = registrationViewModel(navController, entry),
                onBack = { navController.popBackStack() },
                onCreated = {
                    navController.navigate(StoreRoutes.DASHBOARD) {
                        popUpTo(StoreRoutes.ROLE)
                    }
                }
            )
        }

        composable(StoreRoutes.DEVELOPERS) {
            DevelopersListScreen(
                onBack = { navController.popBackStack() },
                onOpenDeveloper = { username ->
                    navController.navigate(StoreRoutes.developerPage(username))
                }
            )
        }

        composable(
            route = StoreRoutes.DEVELOPER_PAGE,
            arguments = listOf(
                navArgument(StoreRoutes.ARG_USERNAME) { type = NavType.StringType },
                navArgument(StoreRoutes.ARG_INVITE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val username = entry.arguments?.getString(StoreRoutes.ARG_USERNAME).orEmpty()
            DeveloperPageScreen(
                username = username,
                invite = entry.arguments?.getString(StoreRoutes.ARG_INVITE),
                onBack = { navController.popBackStack() },
                onOpenInfo = { navController.navigate(StoreRoutes.developerInfo(username)) },
                onReport = { navController.navigate(StoreRoutes.reportPage(username)) },
                onOpenApp = { appId -> navController.navigate(StoreRoutes.appDetails(appId)) }
            )
        }

        composable(
            route = StoreRoutes.DEVELOPER_INFO,
            arguments = listOf(navArgument(StoreRoutes.ARG_USERNAME) { type = NavType.StringType })
        ) { entry ->
            val username = entry.arguments?.getString(StoreRoutes.ARG_USERNAME).orEmpty()
            DeveloperInfoScreen(
                username = username,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = StoreRoutes.APP_DETAILS,
            arguments = listOf(navArgument(StoreRoutes.ARG_APP_ID) { type = NavType.StringType })
        ) { entry ->
            val appId = entry.arguments?.getString(StoreRoutes.ARG_APP_ID).orEmpty()
            AppDetailsScreen(
                appId = appId,
                onBack = { navController.popBackStack() },
                onOpenPage = { username -> navController.navigate(StoreRoutes.developerPage(username)) },
                onWriteReview = { navController.navigate(StoreRoutes.appReview(appId)) }
            )
        }

        composable(
            route = StoreRoutes.APP_REVIEW,
            arguments = listOf(navArgument(StoreRoutes.ARG_APP_ID) { type = NavType.StringType })
        ) { entry ->
            val appId = entry.arguments?.getString(StoreRoutes.ARG_APP_ID).orEmpty()
            ReviewScreen(
                appId = appId,
                onBack = { navController.popBackStack() },
                onSent = { navController.popBackStack() }
            )
        }

        composable(
            route = StoreRoutes.REPORT_PAGE,
            arguments = listOf(navArgument(StoreRoutes.ARG_USERNAME) { type = NavType.StringType })
        ) { entry ->
            val username = entry.arguments?.getString(StoreRoutes.ARG_USERNAME).orEmpty()
            ReportScreen(
                username = username,
                onBack = { navController.popBackStack() },
                onSent = { navController.popBackStack() }
            )
        }

        composable(StoreRoutes.DASHBOARD) {
            DashboardScreen(
                onUpload = { navController.navigate(StoreRoutes.UPLOAD_APP) },
                onUpdate = { navController.navigate(StoreRoutes.UPDATE_APP) },
                onMyApps = { navController.navigate(StoreRoutes.MY_APPS) },
                onEditProfile = { navController.navigate(StoreRoutes.EDIT_PROFILE) },
                onChangePassword = { navController.navigate(StoreRoutes.CHANGE_PASSWORD) },
                onNotifications = { navController.navigate(StoreRoutes.NOTIFICATIONS) },
                onBlocked = { navController.navigate(StoreRoutes.BLOCKED_USERS) },
                onInvitations = { navController.navigate(StoreRoutes.INVITATIONS) },
                onBrowseDevelopers = { navController.navigate(StoreRoutes.DEVELOPERS) },
                onLoggedOut = {
                    navController.navigate(StoreRoutes.ROLE) { popUpTo(StoreRoutes.ROLE) }
                }
            )
        }

        composable(StoreRoutes.EDIT_PROFILE) {
            EditProfileScreen(onBack = { navController.popBackStack() })
        }
        composable(StoreRoutes.CHANGE_PASSWORD) {
            ChangePasswordScreen(onBack = { navController.popBackStack() })
        }
        composable(StoreRoutes.MY_APPS) {
            MyAppsScreen(
                onBack = { navController.popBackStack() },
                onOpenStats = { appId -> navController.navigate(StoreRoutes.appStats(appId)) }
            )
        }
        composable(StoreRoutes.UPLOAD_APP) {
            UploadAppScreen(
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }
        composable(StoreRoutes.UPDATE_APP) {
            UpdateAppScreen(
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }
        composable(StoreRoutes.BLOCKED_USERS) {
            BlockedUsersScreen(onBack = { navController.popBackStack() })
        }
        composable(StoreRoutes.INVITATIONS) {
            InvitationsScreen(onBack = { navController.popBackStack() })
        }
        composable(StoreRoutes.NOTIFICATIONS) {
            NotificationsScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = StoreRoutes.APP_STATS,
            arguments = listOf(navArgument(StoreRoutes.ARG_APP_ID) { type = NavType.StringType })
        ) { entry ->
            val appId = entry.arguments?.getString(StoreRoutes.ARG_APP_ID).orEmpty()
            AppStatsScreen(appId = appId, onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun registrationViewModel(
    navController: NavHostController,
    entry: NavBackStackEntry
): RegistrationViewModel {
    // نسخة واحدة لكل خطوات التسجيل، وإلا تضيع البيانات بين الشاشات
    val owner = remember(entry) { navController.getBackStackEntry(StoreRoutes.REGISTER) }
    return viewModel(viewModelStoreOwner = owner, factory = RegistrationViewModel.Factory)
}
