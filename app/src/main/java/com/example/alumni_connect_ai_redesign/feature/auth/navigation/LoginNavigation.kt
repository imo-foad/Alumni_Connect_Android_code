package com.example.alumni_connect_ai_redesign.feature.auth.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.auth.di.AuthFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.auth.presentation.LoginScreenRoute
import com.example.alumni_connect_ai_redesign.feature.auth.presentation.LoginViewModel
import com.example.alumni_connect_ai_redesign.feature.auth.presentation.LoginViewModelFactory

/**
 * تسجيل شاشة الدخول في الـ NavHost.
 *
 * الشاشة نفسها مش عارفة مسارات: بتقول "نجح الدخول" أو "عايز حساب جديد"،
 * والملف ده الوحيد اللي بيحوّلهم لمسارات.
 *
 * الانتقال بعد النجاح بيمسح شاشة الدخول من الـ back stack (popUpTo inclusive)
 * عشان زر الرجوع ما يرجّعش المستخدم لشاشة الدخول بعد ما دخل.
 */
fun NavGraphBuilder.loginDestination(
    navController: NavController,
    dependencies: AuthFeatureDependencies
) {
    composable(AppRoutes.SIGN_IN) {
        val factory = remember(dependencies) {
            LoginViewModelFactory(
                authRepository = dependencies.authRepository,
                sessionRepository = dependencies.sessionRepository
            )
        }
        val viewModel: LoginViewModel = viewModel(factory = factory)

        LoginScreenRoute(
            viewModel = viewModel,
            onCreateAccount = {
                navController.navigate(AppRoutes.REGISTER) { launchSingleTop = true }
            },
            onSignedIn = {
                navController.navigate(AppRoutes.ENTRY) {
                    popUpTo(AppRoutes.SIGN_IN) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}
