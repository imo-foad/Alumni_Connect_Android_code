package com.example.alumni_connect_ai_redesign.feature.account.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.account.di.AccountFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.account.presentation.AccountActionsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.account.presentation.AccountActionsViewModel
import com.example.alumni_connect_ai_redesign.feature.account.presentation.AccountActionsViewModelFactory

/**
 * تسجيل شاشة إجراءات الحساب.
 *
 * - "تبديل الهوية": بنمسح الـback stack كله ونروح لشاشة الهويات، لأن الهوية
 *   النشطة بتتغيّر من هناك واللوحة القديمة مالهاش معنى بعدها.
 * - "خروج": نفس مسار SettingsNavigation — بنمسح كل حاجة ونروح للدخول.
 */
fun NavGraphBuilder.accountActionsDestination(
    navController: NavController,
    dependencies: AccountFeatureDependencies
) {
    composable(AppRoutes.ACCOUNT_ACTIONS) {
        val factory = remember(dependencies) {
            AccountActionsViewModelFactory(sessionRepository = dependencies.sessionRepository)
        }
        val viewModel: AccountActionsViewModel = viewModel(factory = factory)

        AccountActionsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onSwitchIdentity = {
                navController.navigate(AppRoutes.IDENTITIES) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            },
            onSignedOut = {
                navController.navigate(AppRoutes.SIGN_IN) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}
