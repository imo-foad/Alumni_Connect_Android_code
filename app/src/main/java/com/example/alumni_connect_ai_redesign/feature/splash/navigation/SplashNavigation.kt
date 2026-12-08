package com.example.alumni_connect_ai_redesign.feature.splash.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.splash.di.SplashFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.splash.domain.SplashDestination
import com.example.alumni_connect_ai_redesign.feature.splash.presentation.SplashScreenRoute
import com.example.alumni_connect_ai_redesign.feature.splash.presentation.SplashViewModel
import com.example.alumni_connect_ai_redesign.feature.splash.presentation.SplashViewModelFactory

/**
 * تسجيل شاشة البداية في الـ NavHost.
 *
 * الانتقال بيحصل هنا مش في الشاشة: الشاشة بتقول "الوجهة كذا"، والـ navigation
 * بيحوّلها لمسار وبيشيل شاشة البداية من الـ back stack (popUpTo inclusive)
 * عشان زر الرجوع ما يرجّعش المستخدم لشاشة التحميل.
 */
fun NavGraphBuilder.splashDestination(
    navController: NavController,
    dependencies: SplashFeatureDependencies
) {
    composable(AppRoutes.SPLASH) {
        val factory = remember(dependencies) {
            SplashViewModelFactory(sessionRepository = dependencies.sessionRepository)
        }
        val viewModel: SplashViewModel = viewModel(factory = factory)

        SplashScreenRoute(
            viewModel = viewModel,
            onStartDestination = { destination ->
                navController.navigate(destination.toRoute()) {
                    popUpTo(AppRoutes.SPLASH) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}

/** تحويل قرار الشاشة لمسار — المكان الوحيد اللي بيعرف الاتنين. */
fun SplashDestination.toRoute(): String = when (this) {
    SplashDestination.SIGN_IN -> AppRoutes.SIGN_IN
    SplashDestination.HOME -> AppRoutes.ENTRY
}
