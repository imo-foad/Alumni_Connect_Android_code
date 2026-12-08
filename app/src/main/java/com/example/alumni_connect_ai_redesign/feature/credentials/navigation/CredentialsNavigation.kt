package com.example.alumni_connect_ai_redesign.feature.credentials.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModel
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModelFactory

/** مسار الشهادات والدورات — بيتفتح من صف في الملف الشخصي. */
fun NavGraphBuilder.credentialsDestination(
    navController: NavController,
    dependencies: CredentialsFeatureDependencies
) {
    composable(AppRoutes.PROFILE_CREDENTIALS) {
        val factory = remember(dependencies) {
            CredentialsViewModelFactory(
                credentialsRepository = dependencies.credentialsRepository,
                projectsRepository = dependencies.projectsRepository
            )
        }
        val viewModel: CredentialsViewModel = viewModel(factory = factory)

        CredentialsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
