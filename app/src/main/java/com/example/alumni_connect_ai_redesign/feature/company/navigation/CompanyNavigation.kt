package com.example.alumni_connect_ai_redesign.feature.company.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.company.di.CompanyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantReviewScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantReviewViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantReviewViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantsViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantsViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyCreateScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyCreateViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyCreateViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyDashboardScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyDashboardViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyDashboardViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunitiesScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunitiesViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunitiesViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunityFormScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunityFormViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunityFormViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyProfileScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyProfileViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyProfileViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyTeamScreenRoute
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyTeamViewModel
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyTeamViewModelFactory

/**
 * مسار كل تبويب شركة. المكان الوحيد اللي بيربط [CompanyTab] بمسار؛ القائمة
 * نفسها منقولة من `NAVS.company` في `design.html`.
 */
fun companyRouteFor(tab: CompanyTab): String = when (tab) {
    CompanyTab.DASHBOARD -> AppRoutes.COMPANY_DASHBOARD
    CompanyTab.OPPORTUNITIES -> AppRoutes.COMPANY_OPPORTUNITIES
    CompanyTab.APPLICANTS -> AppRoutes.COMPANY_APPLICANTS
    CompanyTab.TEAM -> AppRoutes.COMPANY_TEAM
    CompanyTab.PROFILE -> AppRoutes.COMPANY_PROFILE
}

/** تبديل تبويب شركة: رسم الشركة نفسه بس، وبترجع للوحة كأساس. */
fun NavController.navigateToCompanyTab(tab: CompanyTab) {
    val route = companyRouteFor(tab)
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(AppRoutes.COMPANY_DASHBOARD) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * شاشات الشركة التسع (٣٩-٥٠). بتتفتح بتفعيل هوية "شركة" من شاشة الهويات.
 * التبويبات بتودّي لشاشات الشركة بس، ومفيش طريق منها لشاشات الخريج.
 */
fun NavGraphBuilder.companyDestinations(
    navController: NavController,
    dependencies: CompanyFeatureDependencies
) {
    composable(AppRoutes.COMPANY_DASHBOARD) {
        val factory = remember(dependencies) { CompanyDashboardViewModelFactory(dependencies.companyRepository) }
        val viewModel: CompanyDashboardViewModel = viewModel(factory = factory)
        CompanyDashboardScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToCompanyTab,
            onCreateCompany = { navController.navigate(AppRoutes.COMPANY_NEW) },
            onOpenAccount = { navController.navigate(AppRoutes.ACCOUNT_ACTIONS) }
        )
    }

    composable(AppRoutes.COMPANY_NEW) {
        val factory = remember(dependencies) { CompanyCreateViewModelFactory(dependencies.companyRepository) }
        val viewModel: CompanyCreateViewModel = viewModel(factory = factory)
        CompanyCreateScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onCreated = {
                // اللوحة بتتبني من جديد عشان تقرا الشركة اللي اتعملت.
                navController.navigate(AppRoutes.COMPANY_DASHBOARD) {
                    popUpTo(AppRoutes.COMPANY_DASHBOARD) { inclusive = true }
                }
            }
        )
    }

    composable(AppRoutes.COMPANY_PROFILE) {
        val factory = remember(dependencies) { CompanyProfileViewModelFactory(dependencies.companyRepository) }
        val viewModel: CompanyProfileViewModel = viewModel(factory = factory)
        CompanyProfileScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToCompanyTab
        )
    }

    composable(AppRoutes.COMPANY_TEAM) {
        val factory = remember(dependencies) { CompanyTeamViewModelFactory(dependencies.teamRepository) }
        val viewModel: CompanyTeamViewModel = viewModel(factory = factory)
        CompanyTeamScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToCompanyTab
        )
    }

    composable(AppRoutes.COMPANY_OPPORTUNITIES) {
        val factory = remember(dependencies) {
            CompanyOpportunitiesViewModelFactory(dependencies.opportunityRepository, dependencies.accessRepository)
        }
        val viewModel: CompanyOpportunitiesViewModel = viewModel(factory = factory)
        CompanyOpportunitiesScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToCompanyTab,
            onCreate = { navController.navigate(AppRoutes.COMPANY_OPPORTUNITY_NEW) },
            onOpen = { id -> navController.navigate(AppRoutes.companyOpportunityEdit(id)) }
        )
    }

    composable(AppRoutes.COMPANY_OPPORTUNITY_NEW) {
        val factory = remember(dependencies) {
            CompanyOpportunityFormViewModelFactory(dependencies.opportunityRepository, dependencies.accessRepository, null)
        }
        val viewModel: CompanyOpportunityFormViewModel = viewModel(factory = factory)
        CompanyOpportunityFormScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onDone = { navController.navigateToCompanyTab(CompanyTab.OPPORTUNITIES) }
        )
    }

    composable(
        route = AppRoutes.COMPANY_OPPORTUNITY_EDIT,
        arguments = listOf(navArgument(AppRoutes.OPPORTUNITY_ID_ARG) { type = NavType.StringType })
    ) { entry ->
        val opportunityId = entry.arguments?.getString(AppRoutes.OPPORTUNITY_ID_ARG).orEmpty()
        val factory = remember(dependencies, opportunityId) {
            CompanyOpportunityFormViewModelFactory(
                dependencies.opportunityRepository,
                dependencies.accessRepository,
                opportunityId
            )
        }
        val viewModel: CompanyOpportunityFormViewModel = viewModel(factory = factory)
        CompanyOpportunityFormScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onDone = { navController.navigateUp() }
        )
    }

    composable(AppRoutes.COMPANY_APPLICANTS) {
        val factory = remember(dependencies) { ApplicantsViewModelFactory(dependencies.applicantRepository) }
        val viewModel: ApplicantsViewModel = viewModel(factory = factory)
        ApplicantsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToCompanyTab,
            onOpenApplicant = { id -> navController.navigate(AppRoutes.companyApplicant(id)) }
        )
    }

    composable(
        route = AppRoutes.COMPANY_APPLICANT,
        arguments = listOf(navArgument(AppRoutes.APPLICANT_ID_ARG) { type = NavType.StringType })
    ) { entry ->
        val applicantId = entry.arguments?.getString(AppRoutes.APPLICANT_ID_ARG).orEmpty()
        val factory = remember(dependencies, applicantId) {
            ApplicantReviewViewModelFactory(dependencies.applicantRepository, applicantId)
        }
        val viewModel: ApplicantReviewViewModel = viewModel(factory = factory)
        ApplicantReviewScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
