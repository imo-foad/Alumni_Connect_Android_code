package com.example.alumni_connect_ai_redesign.feature.opportunities.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.opportunities.di.OpportunitiesFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunitiesScreenRoute
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunitiesViewModel
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunitiesViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunityDetailScreenRoute
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunityDetailViewModel
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunityDetailViewModelFactory

/**
 * تسجيل قائمة الفرص (١٠) وتفاصيل الفرصة (١١) في الـ NavHost.
 *
 * معرّف الفرصة بيمرّ كوسيط في المسار، فالتفاصيل بتقرأه من غير حالة عامة.
 * "تقدّم الآن" بيروح لمسار التقديم، والتبويبات بتمرّ على [navigateToTab].
 */
fun NavGraphBuilder.opportunitiesDestination(
    navController: NavController,
    dependencies: OpportunitiesFeatureDependencies
) {
    composable(AppRoutes.OPPORTUNITIES) {
        val factory = remember(dependencies) {
            OpportunitiesViewModelFactory(opportunityRepository = dependencies.opportunityRepository)
        }
        val viewModel: OpportunitiesViewModel = viewModel(factory = factory)

        OpportunitiesScreenRoute(
            viewModel = viewModel,
            onOpenOpportunity = { id -> navController.navigate(AppRoutes.opportunityDetail(id)) },
            onSelectTab = { tab -> navController.navigateToTab(tab) }
        )
    }
}

/** شاشة ١١ — تفاصيل الفرصة. */
fun NavGraphBuilder.opportunityDetailDestination(
    navController: NavController,
    dependencies: OpportunitiesFeatureDependencies
) {
    composable(
        route = AppRoutes.OPPORTUNITY_DETAIL,
        arguments = listOf(
            navArgument(AppRoutes.OPPORTUNITY_ID_ARG) { type = NavType.StringType }
        )
    ) { entry ->
        val opportunityId = entry.arguments
            ?.getString(AppRoutes.OPPORTUNITY_ID_ARG)
            .orEmpty()

        val factory = remember(dependencies, opportunityId) {
            OpportunityDetailViewModelFactory(
                opportunityRepository = dependencies.opportunityRepository,
                opportunityId = opportunityId
            )
        }
        val viewModel: OpportunityDetailViewModel = viewModel(factory = factory)

        OpportunityDetailScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onApply = { navController.navigate(AppRoutes.opportunityApply(opportunityId)) }
        )
    }
}
