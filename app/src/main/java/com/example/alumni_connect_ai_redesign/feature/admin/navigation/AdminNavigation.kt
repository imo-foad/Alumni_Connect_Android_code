package com.example.alumni_connect_ai_redesign.feature.admin.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AdminTab
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.feature.admin.di.AdminFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminCompaniesScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminCompaniesViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminCompaniesViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminDashboardScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminDashboardViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminDashboardViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminDeletionsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminDeletionsViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminDeletionsViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminIdentitiesScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminIdentitiesViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminIdentitiesViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminJobFormScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminJobFormViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminJobFormViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminModerationScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminModerationViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminModerationViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminOwnershipScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminOwnershipViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminOwnershipViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminPermissionsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminPermissionsViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminPermissionsViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminPlatformJobsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminPlatformJobsViewModel
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.AdminPlatformJobsViewModelFactory

/** مسار كل تبويب أدمن. المكان الوحيد اللي بيربط [AdminTab] بمسار (من `NAVS.admin` في `design.html`). */
fun adminRouteFor(tab: AdminTab): String = when (tab) {
    AdminTab.DASHBOARD -> AppRoutes.ADMIN_DASHBOARD
    AdminTab.COMPANIES -> AppRoutes.ADMIN_COMPANIES
    AdminTab.MODERATION -> AppRoutes.ADMIN_MODERATION
    AdminTab.IDENTITIES -> AppRoutes.ADMIN_IDENTITIES
    AdminTab.PERMISSIONS -> AppRoutes.ADMIN_PERMISSIONS
}

/** تبديل تبويب أدمن: رسم الأدمن نفسه بس، وبترجع للوحة كأساس. */
fun NavController.navigateToAdminTab(tab: AdminTab) {
    val route = adminRouteFor(tab)
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(AppRoutes.ADMIN_DASHBOARD) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * شاشات الإدارة (٥١-٥٧ + نموذجا الوظيفة والملكية). بتتفتح بتفعيل هوية "أدمن" من شاشة الهويات،
 * والسيرفر هو اللي بيتحقق من الصلاحية في كل استدعاء.
 */
fun NavGraphBuilder.adminDestinations(
    navController: NavController,
    dependencies: AdminFeatureDependencies
) {
    composable(AppRoutes.ADMIN_DASHBOARD) {
        val factory = remember(dependencies) { AdminDashboardViewModelFactory(dependencies.dashboardRepository) }
        val viewModel: AdminDashboardViewModel = viewModel(factory = factory)
        AdminDashboardScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToAdminTab,
            onOpenJobs = { navController.navigate(AppRoutes.ADMIN_JOBS) },
            onOpenDeletions = { navController.navigate(AppRoutes.ADMIN_DELETIONS) },
            onOpenAccount = { navController.navigate(AppRoutes.ACCOUNT_ACTIONS) }
        )
    }

    composable(AppRoutes.ADMIN_COMPANIES) {
        val factory = remember(dependencies) { AdminCompaniesViewModelFactory(dependencies.companyReviewRepository) }
        val viewModel: AdminCompaniesViewModel = viewModel(factory = factory)
        AdminCompaniesScreenRoute(viewModel = viewModel, onBack = { navController.navigateUp() })
    }

    composable(AppRoutes.ADMIN_IDENTITIES) {
        val factory = remember(dependencies) { AdminIdentitiesViewModelFactory(dependencies.identityReviewRepository) }
        val viewModel: AdminIdentitiesViewModel = viewModel(factory = factory)
        AdminIdentitiesScreenRoute(viewModel = viewModel, onBack = { navController.navigateUp() })
    }

    composable(AppRoutes.ADMIN_MODERATION) {
        val factory = remember(dependencies) { AdminModerationViewModelFactory(dependencies.moderationRepository) }
        val viewModel: AdminModerationViewModel = viewModel(factory = factory)
        AdminModerationScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToAdminTab
        )
    }

    composable(AppRoutes.ADMIN_JOBS) {
        val factory = remember(dependencies) { AdminPlatformJobsViewModelFactory(dependencies.platformJobRepository) }
        val viewModel: AdminPlatformJobsViewModel = viewModel(factory = factory)
        AdminPlatformJobsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onNewJob = { navController.navigate(AppRoutes.ADMIN_JOB_NEW) },
            onEditJob = { jobId -> navController.navigate(AppRoutes.adminJobEdit(jobId)) }
        )
    }

    composable(AppRoutes.ADMIN_JOB_NEW) {
        val factory = remember(dependencies) { AdminJobFormViewModelFactory(dependencies.platformJobRepository, null) }
        val viewModel: AdminJobFormViewModel = viewModel(factory = factory)
        AdminJobFormScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onSaved = { navController.reopenAdminJobs() }
        )
    }

    composable(
        route = AppRoutes.ADMIN_JOB_EDIT,
        arguments = listOf(navArgument(AppRoutes.ADMIN_JOB_ID_ARG) { type = NavType.StringType })
    ) { entry ->
        val jobId = entry.arguments?.getString(AppRoutes.ADMIN_JOB_ID_ARG).orEmpty()
        val factory = remember(dependencies, jobId) { AdminJobFormViewModelFactory(dependencies.platformJobRepository, jobId) }
        val viewModel: AdminJobFormViewModel = viewModel(factory = factory)
        AdminJobFormScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onSaved = { navController.reopenAdminJobs() }
        )
    }

    composable(AppRoutes.ADMIN_DELETIONS) {
        val factory = remember(dependencies) { AdminDeletionsViewModelFactory(dependencies.deletionRepository) }
        val viewModel: AdminDeletionsViewModel = viewModel(factory = factory)
        AdminDeletionsScreenRoute(viewModel = viewModel, onBack = { navController.navigateUp() })
    }

    composable(AppRoutes.ADMIN_PERMISSIONS) {
        val factory = remember(dependencies) { AdminPermissionsViewModelFactory(dependencies.permissionRepository) }
        val viewModel: AdminPermissionsViewModel = viewModel(factory = factory)
        AdminPermissionsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onOpenTab = navController::navigateToAdminTab,
            onOpenOwnership = { kind -> navController.navigate(AppRoutes.adminOwnership(kind.name)) }
        )
    }

    composable(
        route = AppRoutes.ADMIN_OWNERSHIP,
        arguments = listOf(navArgument(AppRoutes.ADMIN_KIND_ARG) { type = NavType.StringType })
    ) { entry ->
        val kind = OwnershipKind.entries.firstOrNull {
            it.name == entry.arguments?.getString(AppRoutes.ADMIN_KIND_ARG)
        } ?: OwnershipKind.OWNER
        val factory = remember(dependencies, kind) { AdminOwnershipViewModelFactory(dependencies.ownershipRepository, kind) }
        val viewModel: AdminOwnershipViewModel = viewModel(factory = factory)
        AdminOwnershipScreenRoute(viewModel = viewModel, onBack = { navController.navigateUp() })
    }
}

/** بعد حفظ نموذج الوظيفة: قايمة الوظائف بتتبني من جديد عشان تقرا الجديد. */
private fun NavController.reopenAdminJobs() {
    navigate(AppRoutes.ADMIN_JOBS) {
        popUpTo(AppRoutes.ADMIN_JOBS) { inclusive = true }
    }
}
