package com.example.alumni_connect_ai_redesign.feature.notifications.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.notifications.di.NotificationsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.notifications.presentation.NotificationsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.notifications.presentation.NotificationsViewModel
import com.example.alumni_connect_ai_redesign.feature.notifications.presentation.NotificationsViewModelFactory

/** تسجيل شاشة الإشعارات (٣٥) في الـ NavHost — بدّلت الوجهة المؤقتة القديمة. */
fun NavGraphBuilder.notificationsDestination(
    navController: NavController,
    dependencies: NotificationsFeatureDependencies
) {
    composable(AppRoutes.NOTIFICATIONS) {
        val factory = remember(dependencies) {
            NotificationsViewModelFactory(
                notificationRepository = dependencies.notificationRepository
            )
        }
        val viewModel: NotificationsViewModel = viewModel(factory = factory)

        NotificationsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
