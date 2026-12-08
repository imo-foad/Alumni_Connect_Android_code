package com.example.alumni_connect_ai_redesign.feature.settings.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.settings.di.SettingsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.settings.presentation.SettingsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.settings.presentation.SettingsViewModel
import com.example.alumni_connect_ai_redesign.feature.settings.presentation.SettingsViewModelFactory

/**
 * تسجيل شاشة الإعدادات (٣٦) في الـ NavHost.
 *
 * بعد تسجيل الخروج بنمسح كل الـ back stack ونروح للدخول، عشان زر الرجوع ما
 * يرجّعش لشاشة محتاجة جلسة.
 */
fun NavGraphBuilder.settingsDestination(
    navController: NavController,
    dependencies: SettingsFeatureDependencies
) {
    composable(AppRoutes.SETTINGS) {
        val factory = remember(dependencies) {
            SettingsViewModelFactory(
                settingsRepository = dependencies.settingsRepository,
                languagePreferences = dependencies.languagePreferences,
                sessionRepository = dependencies.sessionRepository
            )
        }
        val viewModel: SettingsViewModel = viewModel(factory = factory)

        SettingsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onSignedOut = {
                navController.navigate(AppRoutes.SIGN_IN) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}
