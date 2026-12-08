package com.example.alumni_connect_ai_redesign.feature.program.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.program.di.ProgramFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.program.presentation.ProgramDetailScreenRoute
import com.example.alumni_connect_ai_redesign.feature.program.presentation.ProgramDetailViewModel
import com.example.alumni_connect_ai_redesign.feature.program.presentation.ProgramDetailViewModelFactory

/**
 * تسجيل شاشة تفاصيل البرنامج (١٥ و١٦).
 *
 * معرّف البرنامج بييجي من المسار، وبيتمرّر للمصنع عشان الـ ViewModel يحمّل
 * البرنامج الصح من أول لحظة.
 */
fun NavGraphBuilder.programDetailDestination(
    navController: NavController,
    dependencies: ProgramFeatureDependencies
) {
    composable(
        route = AppRoutes.PROGRAM_DETAIL,
        arguments = listOf(
            navArgument(AppRoutes.PROGRAM_ID_ARG) { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val programId = backStackEntry.arguments
            ?.getString(AppRoutes.PROGRAM_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, programId) {
            ProgramDetailViewModelFactory(
                programRepository = dependencies.programRepository,
                programId = programId
            )
        }
        val viewModel: ProgramDetailViewModel = viewModel(factory = factory)

        ProgramDetailScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
