package com.example.alumni_connect_ai_redesign.feature.profile.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.profile.di.ProfileFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.CareerScreenRoute
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.CareerViewModel
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.CareerViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfessionalScreenRoute
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfessionalViewModel
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfessionalViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfileScreenRoute
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfileViewModel
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfileViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.SkillsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.SkillsViewModel
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.SkillsViewModelFactory

/**
 * تسجيل شاشات الملف الشخصي الخمس (٢٨–٣٣).
 *
 * كل فعل في ٢٨ بيتحوّل لمسار: الملف المهني، المهارات، المسار الوظيفي،
 * سيري الذاتية (نفس مسار حزمة السيرة)، المعلومات الأكاديمية (٣٤)، والإعدادات (٣٦).
 * الرجوع من أي واحدة بيرجع لملفي لأنها كلها بتتفتح بـ navigate عادي.
 */
fun NavGraphBuilder.profileDestination(
    navController: NavController,
    dependencies: ProfileFeatureDependencies
) {
    composable(AppRoutes.PROFILE) {
        val factory = remember(dependencies) {
            ProfileViewModelFactory(
                profileRepository = dependencies.profileRepository,
                studentDashboardRepository = dependencies.studentDashboardRepository
            )
        }
        val viewModel: ProfileViewModel = viewModel(factory = factory)

        ProfileScreenRoute(
            viewModel = viewModel,
            onOpenProfessional = { navController.navigate(AppRoutes.PROFILE_PROFESSIONAL) },
            onOpenSkills = { navController.navigate(AppRoutes.PROFILE_SKILLS) },
            onOpenCareer = { navController.navigate(AppRoutes.PROFILE_CAREER) },
            onOpenCv = { navController.navigate(AppRoutes.CV_FILES) },
            onOpenAcademic = { navController.navigate(AppRoutes.PROFILE_ACADEMIC) },
            onOpenCredentials = { navController.navigate(AppRoutes.PROFILE_CREDENTIALS) },
            onOpenIdentities = { navController.navigate(AppRoutes.IDENTITIES) },
            onOpenInsights = { navController.navigate(AppRoutes.INSIGHTS) },
            onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
            onSelectTab = { tab -> navController.navigateToTab(tab) }
        )
    }
}

fun NavGraphBuilder.profileProfessionalDestination(
    navController: NavController,
    dependencies: ProfileFeatureDependencies
) {
    composable(AppRoutes.PROFILE_PROFESSIONAL) {
        val factory = remember(dependencies) {
            ProfessionalViewModelFactory(profileRepository = dependencies.profileRepository)
        }
        val viewModel: ProfessionalViewModel = viewModel(factory = factory)

        ProfessionalScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}

fun NavGraphBuilder.profileSkillsDestination(
    navController: NavController,
    dependencies: ProfileFeatureDependencies
) {
    composable(AppRoutes.PROFILE_SKILLS) {
        val factory = remember(dependencies) {
            SkillsViewModelFactory(profileRepository = dependencies.profileRepository)
        }
        val viewModel: SkillsViewModel = viewModel(factory = factory)

        SkillsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}

fun NavGraphBuilder.profileCareerDestination(
    navController: NavController,
    dependencies: ProfileFeatureDependencies
) {
    composable(AppRoutes.PROFILE_CAREER) {
        val factory = remember(dependencies) {
            CareerViewModelFactory(profileRepository = dependencies.profileRepository)
        }
        val viewModel: CareerViewModel = viewModel(factory = factory)

        CareerScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}