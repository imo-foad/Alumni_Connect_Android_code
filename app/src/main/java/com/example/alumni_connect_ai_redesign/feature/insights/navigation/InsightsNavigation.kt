package com.example.alumni_connect_ai_redesign.feature.insights.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.insights.di.InsightsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.insights.presentation.InsightsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.insights.presentation.InsightsViewModel
import com.example.alumni_connect_ai_redesign.feature.insights.presentation.InsightsViewModelFactory

/**
 * تسجيل شاشة الرؤى المهنية (٢٠).
 *
 * "تعلّم مقترح" بيفتح تفاصيل البرنامج (١٥/١٦).
 */
fun NavGraphBuilder.insightsDestination(
    navController: NavController,
    dependencies: InsightsFeatureDependencies
) {
    composable(AppRoutes.INSIGHTS) {
        val factory = remember(dependencies) {
            InsightsViewModelFactory(insightRepository = dependencies.insightRepository)
        }
        val viewModel: InsightsViewModel = viewModel(factory = factory)

        InsightsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenProgram = { programId ->
                navController.navigate(AppRoutes.programDetail(programId))
            }
        )
    }
}
