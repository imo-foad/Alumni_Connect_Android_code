package com.example.alumni_connect_ai_redesign.feature.application.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.application.di.ApplicationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.application.presentation.ApplicationDetailScreenRoute
import com.example.alumni_connect_ai_redesign.feature.application.presentation.ApplicationDetailViewModel
import com.example.alumni_connect_ai_redesign.feature.application.presentation.ApplicationDetailViewModelFactory

/** تسجيل شاشة تفاصيل الطلب (١٣) في الـ NavHost. */
fun NavGraphBuilder.applicationDetailDestination(
    navController: NavController,
    dependencies: ApplicationFeatureDependencies
) {
    composable(
        route = AppRoutes.APPLICATION_DETAIL,
        arguments = listOf(
            navArgument(AppRoutes.APPLICATION_ID_ARG) { type = NavType.StringType }
        )
    ) { entry ->
        val applicationId = entry.arguments
            ?.getString(AppRoutes.APPLICATION_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, applicationId) {
            ApplicationDetailViewModelFactory(
                applicationRepository = dependencies.applicationRepository,
                applicationId = applicationId
            )
        }
        val viewModel: ApplicationDetailViewModel = viewModel(factory = factory)

        ApplicationDetailScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
