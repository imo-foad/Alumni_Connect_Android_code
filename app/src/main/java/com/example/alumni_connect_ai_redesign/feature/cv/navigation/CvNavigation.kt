package com.example.alumni_connect_ai_redesign.feature.cv.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.cv.di.CvFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvFilesScreenRoute
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvFilesViewModel
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvFilesViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvSuggestionsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvSuggestionsViewModel
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvSuggestionsViewModelFactory

/**
 * تسجيل شاشتَي السيرة: الملفات (٢١) والاقتراحات (٢٢).
 *
 * "تحليل السيرة" بيفتح اقتراحات نفس الملف، والتأكيد بيرجع للقائمة.
 */
fun NavGraphBuilder.cvFilesDestination(
    navController: NavController,
    dependencies: CvFeatureDependencies
) {
    composable(AppRoutes.CV_FILES) {
        val factory = remember(dependencies) {
            CvFilesViewModelFactory(cvRepository = dependencies.cvRepository)
        }
        val viewModel: CvFilesViewModel = viewModel(factory = factory)

        CvFilesScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenSuggestions = { cvId ->
                navController.navigate(AppRoutes.cvSuggestions(cvId))
            }
        )
    }
}

fun NavGraphBuilder.cvSuggestionsDestination(
    navController: NavController,
    dependencies: CvFeatureDependencies
) {
    composable(
        route = AppRoutes.CV_SUGGESTIONS,
        arguments = listOf(
            navArgument(AppRoutes.CV_ID_ARG) { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val cvId = backStackEntry.arguments
            ?.getString(AppRoutes.CV_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, cvId) {
            CvSuggestionsViewModelFactory(
                cvRepository = dependencies.cvRepository,
                cvId = cvId
            )
        }
        val viewModel: CvSuggestionsViewModel = viewModel(factory = factory)

        CvSuggestionsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
