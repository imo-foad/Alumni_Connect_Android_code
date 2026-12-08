package com.example.alumni_connect_ai_redesign.feature.academic.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.academic.di.AcademicFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.academic.presentation.AcademicScreenRoute
import com.example.alumni_connect_ai_redesign.feature.academic.presentation.AcademicViewModel
import com.example.alumni_connect_ai_redesign.feature.academic.presentation.AcademicViewModelFactory

/** تسجيل شاشة المعلومات الأكاديمية (٣٤) في الـ NavHost. */
fun NavGraphBuilder.academicDestination(
    navController: NavController,
    dependencies: AcademicFeatureDependencies
) {
    composable(AppRoutes.PROFILE_ACADEMIC) {
        val factory = remember(dependencies) {
            AcademicViewModelFactory(academicRepository = dependencies.academicRepository)
        }
        val viewModel: AcademicViewModel = viewModel(factory = factory)

        AcademicScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
