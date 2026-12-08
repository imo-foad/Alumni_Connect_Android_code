package com.example.alumni_connect_ai_redesign.feature.recommendations.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.recommendations.di.RecommendationsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationsViewModel
import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationsViewModelFactory

/**
 * تسجيل شاشة التوصيات (١٩).
 *
 * كارت البرنامج بيفتح تفاصيل البرنامج (١٥/١٦)، وأي كارت تاني بيفتح تفاصيل
 * الفرصة (١١) بمعرّفها.
 */
fun NavGraphBuilder.recommendationsDestination(
    navController: NavController,
    dependencies: RecommendationsFeatureDependencies
) {
    composable(AppRoutes.RECOMMENDATIONS) {
        val factory = remember(dependencies) {
            RecommendationsViewModelFactory(
                recommendationRepository = dependencies.recommendationRepository
            )
        }
        val viewModel: RecommendationsViewModel = viewModel(factory = factory)

        RecommendationsScreenRoute(
            viewModel = viewModel,
            onOpenRecommendation = { item ->
                // إشارة الترتيب: بنسجّل الفتح قبل التنقّل، والفشل مش بيمنعه.
                viewModel.onRecommendationOpened(item)
                if (item.isProgram) {
                    navController.navigate(AppRoutes.programDetail(item.id))
                } else {
                    navController.navigate(AppRoutes.opportunityDetail(item.id))
                }
            },
            onSelectTab = { tab -> navController.navigateToTab(tab) }
        )
    }
}
