package com.example.alumni_connect_ai_redesign.feature.registration.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.registration.di.RegistrationFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.registration.presentation.RegistrationDetailScreenRoute
import com.example.alumni_connect_ai_redesign.feature.registration.presentation.RegistrationDetailViewModel
import com.example.alumni_connect_ai_redesign.feature.registration.presentation.RegistrationDetailViewModelFactory

/**
 * تسجيل شاشة تسجيلي (١٧ و١٨).
 *
 * كارت البرنامج في الشاشة بيفتح تفاصيل البرنامج (١٥ و١٦) بنفس المعرّف.
 */
fun NavGraphBuilder.registrationDetailDestination(
    navController: NavController,
    dependencies: RegistrationFeatureDependencies
) {
    composable(
        route = AppRoutes.REGISTRATION_DETAIL,
        arguments = listOf(
            navArgument(AppRoutes.REGISTRATION_ID_ARG) { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val registrationId = backStackEntry.arguments
            ?.getString(AppRoutes.REGISTRATION_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, registrationId) {
            RegistrationDetailViewModelFactory(
                programRepository = dependencies.programRepository,
                registrationId = registrationId
            )
        }
        val viewModel: RegistrationDetailViewModel = viewModel(factory = factory)

        RegistrationDetailScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenProgram = { programId ->
                navController.navigate(AppRoutes.programDetail(programId))
            }
        )
    }
}
