package com.example.alumni_connect_ai_redesign.feature.apply.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.apply.di.ApplyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.apply.presentation.ApplyScreenRoute
import com.example.alumni_connect_ai_redesign.feature.apply.presentation.ApplyViewModel
import com.example.alumni_connect_ai_redesign.feature.apply.presentation.ApplyViewModelFactory

/**
 * تسجيل شاشة التقديم (١٢) في الـ NavHost.
 *
 * الإرسال بيروح لشاشة تفاصيل الطلب (١٣) وبيدفعها مكان شاشة التقديم، فزر
 * الرجوع من ١٣ بيرجع للفرصة مش للفورم المليان.
 */
fun NavGraphBuilder.applyDestination(
    navController: NavController,
    dependencies: ApplyFeatureDependencies
) {
    composable(
        route = AppRoutes.APPLY,
        arguments = listOf(
            navArgument(AppRoutes.OPPORTUNITY_ID_ARG) { type = NavType.StringType }
        )
    ) { entry ->
        val opportunityId = entry.arguments
            ?.getString(AppRoutes.OPPORTUNITY_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, opportunityId) {
            ApplyViewModelFactory(
                applicationRepository = dependencies.applicationRepository,
                opportunityId = opportunityId
            )
        }
        val viewModel: ApplyViewModel = viewModel(factory = factory)

        ApplyScreenRoute(
            viewModel = viewModel,
            onCancel = { navController.navigateUp() },
            onSubmitted = { applicationId ->
                navController.navigate(AppRoutes.applicationDetail(applicationId)) {
                    popUpTo(AppRoutes.APPLY) { inclusive = true }
                }
            }
        )
    }
}
