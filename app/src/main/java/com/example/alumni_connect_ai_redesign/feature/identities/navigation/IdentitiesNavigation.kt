package com.example.alumni_connect_ai_redesign.feature.identities.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.feature.identities.di.IdentitiesFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.identities.presentation.IdentitiesScreenRoute
import com.example.alumni_connect_ai_redesign.feature.identities.presentation.IdentitiesViewModel
import com.example.alumni_connect_ai_redesign.feature.identities.presentation.IdentitiesViewModelFactory

/** تسجيل شاشة الهويات (٠٨ و٠٩) في الـ NavHost. */
fun NavGraphBuilder.identitiesDestination(
    navController: NavController,
    dependencies: IdentitiesFeatureDependencies
) {
    composable(AppRoutes.IDENTITIES) {
        val factory = remember(dependencies) {
            IdentitiesViewModelFactory(identityRepository = dependencies.identityRepository)
        }
        val viewModel: IdentitiesViewModel = viewModel(factory = factory)

        IdentitiesScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onSelectTab = { tab -> navController.navigateToTab(tab) },
            onOpenRoleDashboard = { kind ->
                when (kind) {
                    IdentityKind.STUDENT -> navController.navigate(AppRoutes.STUDENT_DASHBOARD) {
                        popUpTo(AppRoutes.IDENTITIES) { inclusive = true }
                    }

                    IdentityKind.FACULTY -> navController.navigate(AppRoutes.DASHBOARD_FACULTY) {
                        popUpTo(AppRoutes.IDENTITIES) { inclusive = true }
                    }

                    // الخريج مالوش لوحة: بيرجع للرئيسية، وشاشة الهويات بتتقفل.
                    IdentityKind.GRADUATE -> navController.navigateToTab(AppTab.HOME)
                    IdentityKind.COMPANY -> navController.navigate(AppRoutes.COMPANY_DASHBOARD) {
                        popUpTo(AppRoutes.IDENTITIES) { inclusive = true }
                    }

                    IdentityKind.ADMIN -> navController.navigate(AppRoutes.ADMIN_DASHBOARD) {
                        popUpTo(AppRoutes.IDENTITIES) { inclusive = true }
                    }
                }
            }
        )
    }
}
