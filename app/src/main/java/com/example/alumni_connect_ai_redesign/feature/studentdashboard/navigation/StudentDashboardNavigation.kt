package com.example.alumni_connect_ai_redesign.feature.studentdashboard.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.di.StudentDashboardFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.presentation.StudentDashboardScreenRoute
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.presentation.StudentDashboardViewModel
import com.example.alumni_connect_ai_redesign.feature.studentdashboard.presentation.StudentDashboardViewModelFactory

/**
 * تسجيل لوحة الطالب (٣٧) في الـ NavHost.
 *
 * البرامج التدريبية بتروح لنشاطي لأن التسجيلات نفسها معروضة هناك في تبويب
 * "تسجيلي" — مفيش شاشة قائمة برامج مستقلة في خريطة الشاشات.
 */
fun NavGraphBuilder.studentDashboardDestination(
    navController: NavController,
    dependencies: StudentDashboardFeatureDependencies
) {
    composable(AppRoutes.STUDENT_DASHBOARD) {
        val factory = remember(dependencies) {
            StudentDashboardViewModelFactory(
                studentDashboardRepository = dependencies.studentDashboardRepository
            )
        }
        val viewModel: StudentDashboardViewModel = viewModel(factory = factory)

        StudentDashboardScreenRoute(
            viewModel = viewModel,
            onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
            onOpenOpportunities = { navController.navigateToTab(AppTab.OPPORTUNITIES) },
            onOpenPrograms = { navController.navigate(AppRoutes.ACTIVITY) },
            onOpenAcademic = { navController.navigate(AppRoutes.PROFILE_ACADEMIC) },
            onOpenProfile = { navController.navigateToTab(AppTab.PROFILE) },
            onSelectTab = { tab -> navController.navigateToTab(tab) },
            onOpenAccount = { navController.navigate(AppRoutes.ACCOUNT_ACTIONS) }
        )
    }
}
