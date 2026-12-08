package com.example.alumni_connect_ai_redesign.feature.activity.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.activity.di.ActivityFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.activity.presentation.ActivityScreenRoute
import com.example.alumni_connect_ai_redesign.feature.activity.presentation.ActivityViewModel
import com.example.alumni_connect_ai_redesign.feature.activity.presentation.ActivityViewModelFactory

/**
 * تسجيل شاشة نشاطي (١٤) في الـ NavHost.
 *
 * سطور تبويب "طلباتي" بتفتح تفاصيل الطلب (١٣) بمعرّفها، وسطور "تسجيلاتي"
 * بتفتح شاشة تسجيلي (١٧ و١٨) بمعرّف التسجيل.
 */
fun NavGraphBuilder.activityDestination(
    navController: NavController,
    dependencies: ActivityFeatureDependencies
) {
    composable(AppRoutes.ACTIVITY) {
        val factory = remember(dependencies) {
            ActivityViewModelFactory(activityRepository = dependencies.activityRepository)
        }
        val viewModel: ActivityViewModel = viewModel(factory = factory)

        ActivityScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenApplication = { applicationId ->
                navController.navigate(AppRoutes.applicationDetail(applicationId))
            },
            onOpenRegistration = { registrationId ->
                navController.navigate(AppRoutes.registrationDetail(registrationId))
            }
        )
    }
}
