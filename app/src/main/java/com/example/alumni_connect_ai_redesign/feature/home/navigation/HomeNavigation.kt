package com.example.alumni_connect_ai_redesign.feature.home.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.home.di.HomeFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.home.presentation.HomeScreenRoute
import com.example.alumni_connect_ai_redesign.feature.home.presentation.HomeViewModel
import com.example.alumni_connect_ai_redesign.feature.home.presentation.HomeViewModelFactory

/**
 * تسجيل لوحة الخريج (٠٧) في الـ NavHost.
 *
 * كل الأفعال هنا بتتحوّل لمسارات: الجرس للإشعارات، الصورة و"أكمل الآن"
 * للملف الشخصي/المهني، صف التوصية لشاشة التوصيات، وآخر نشاط لتفاصيل الطلب.
 * التبويبات بتمرّ على [navigateToTab] عشان الحالة تتحفظ.
 */
fun NavGraphBuilder.homeDestination(
    navController: NavController,
    dependencies: HomeFeatureDependencies
) {
    composable(AppRoutes.HOME) {
        val factory = remember(dependencies) {
            HomeViewModelFactory(homeRepository = dependencies.homeRepository)
        }
        val viewModel: HomeViewModel = viewModel(factory = factory)

        HomeScreenRoute(
            viewModel = viewModel,
            onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
            onOpenProfile = { navController.navigate(AppRoutes.PROFILE) },
            onOpenCompletion = { navController.navigate(AppRoutes.PROFILE) },
            onOpenRecommendation = { navController.navigate(AppRoutes.RECOMMENDATIONS) },
            onOpenActivity = { activityId -> navController.navigate(AppRoutes.applicationDetail(activityId)) },
            onOpenActivityList = { navController.navigate(AppRoutes.ACTIVITY) },
            onSelectTab = { tab -> navController.navigateToTab(tab) }
        )
    }
}
