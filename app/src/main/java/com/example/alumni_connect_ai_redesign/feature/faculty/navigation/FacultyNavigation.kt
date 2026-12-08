package com.example.alumni_connect_ai_redesign.feature.faculty.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.navigateToTab
import com.example.alumni_connect_ai_redesign.feature.faculty.di.FacultyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyAcademicScreenRoute
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyAcademicViewModel
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyAcademicViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyDashboardScreenRoute
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyDashboardViewModel
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyDashboardViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyProjectsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyProjectsViewModel
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyProjectsViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyProfileScreenRoute

/**
 * تسجيل شاشات هيئة التدريس: اللوحة (٣٨)، السجل الأكاديمي الكامل، ومشاريع التخرج.
 *
 * اللوحة بتتفتح بتفعيل هوية "هيئة تدريس" من شاشة الهويات، وصفوف "الوصول" فيها
 * بتودّي للمجتمع (نفس تبويب المجتمع) والفرص (نفس تبويب الفرص) والمشاريع.
 */
fun NavGraphBuilder.facultyDashboardDestination(
    navController: NavController,
    dependencies: FacultyFeatureDependencies
) {
    composable(AppRoutes.DASHBOARD_FACULTY) {
        val factory = remember(dependencies) {
            FacultyDashboardViewModelFactory(facultyRepository = dependencies.facultyRepository)
        }
        val viewModel: FacultyDashboardViewModel = viewModel(factory = factory)

        FacultyDashboardScreenRoute(
            viewModel = viewModel,
            onOpenAcademic = { navController.navigate(AppRoutes.FACULTY_ACADEMIC) },
            onOpenProjects = { navController.navigate(AppRoutes.FACULTY_PROJECTS) },
            onOpenCommunity = { navController.navigateToTab(AppTab.COMMUNITY) },
            onOpenOpportunities = { navController.navigateToTab(AppTab.OPPORTUNITIES) },
            // ملف الخريج مش متاح لحساب هيئة تدريس، فتبويب ملفي بيفتح صفحة الهيئة،
            // وتبويب الرئيسية بيفضل على اللوحة بدل ما ينط لشل الخريج.
            onOpenProfile = { navController.navigate(AppRoutes.FACULTY_PROFILE) },
            onSelectTab = { tab ->
                when (tab) {
                    AppTab.HOME -> Unit
                    AppTab.PROFILE -> navController.navigate(AppRoutes.FACULTY_PROFILE)
                    else -> navController.navigateToTab(tab)
                }
            }
        )
    }
}

fun NavGraphBuilder.facultyAcademicDestination(
    navController: NavController,
    dependencies: FacultyFeatureDependencies
) {
    composable(AppRoutes.FACULTY_ACADEMIC) {
        val factory = remember(dependencies) {
            FacultyAcademicViewModelFactory(facultyRepository = dependencies.facultyRepository)
        }
        val viewModel: FacultyAcademicViewModel = viewModel(factory = factory)

        FacultyAcademicScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}

fun NavGraphBuilder.facultyProjectsDestination(
    navController: NavController,
    dependencies: FacultyFeatureDependencies
) {
    composable(AppRoutes.FACULTY_PROJECTS) {
        val factory = remember(dependencies) {
            FacultyProjectsViewModelFactory(facultyRepository = dependencies.facultyRepository)
        }
        val viewModel: FacultyProjectsViewModel = viewModel(factory = factory)

        FacultyProjectsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}

/** صفحة "ملفي" لهيئة التدريس — نفس الـ ViewModel بتاع اللوحة. */
fun NavGraphBuilder.facultyProfileDestination(
    navController: NavController,
    dependencies: FacultyFeatureDependencies
) {
    composable(AppRoutes.FACULTY_PROFILE) {
        val factory = remember(dependencies) {
            FacultyDashboardViewModelFactory(facultyRepository = dependencies.facultyRepository)
        }
        val viewModel: FacultyDashboardViewModel = viewModel(factory = factory)

        FacultyProfileScreenRoute(
            viewModel = viewModel,
            onOpenAcademic = { navController.navigate(AppRoutes.FACULTY_ACADEMIC) },
            onOpenProjects = { navController.navigate(AppRoutes.FACULTY_PROJECTS) },
            onOpenIdentities = { navController.navigate(AppRoutes.IDENTITIES) },
            onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
            onSelectTab = { tab ->
                when (tab) {
                    AppTab.HOME -> navController.navigate(AppRoutes.DASHBOARD_FACULTY) {
                        popUpTo(AppRoutes.DASHBOARD_FACULTY) { inclusive = false }
                        launchSingleTop = true
                    }

                    AppTab.PROFILE -> Unit
                    else -> navController.navigateToTab(tab)
                }
            }
        )
    }
}
