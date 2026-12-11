package com.example.alumni_connect_ai_redesign.feature.verify.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.verify.di.VerifyFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifiedViewModel
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifiedViewModelFactory
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifyConfirmedScreenRoute
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifyScreenRoute
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifyViewModel
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifyViewModelFactory

/**
 * تسجيل شاشتي تأكيد البريد في الـ NavHost.
 *
 * البريد بيوصل كوسيط في المسار، فالشاشتين بيعرفوا يعرضوه من غير ما يمرّ في
 * حالة عامة. بعد التأكيد بنستبدل شاشة ٠٥ بشاشة ٠٦ في الـ back stack، لأن
 * الرجوع لـ"بانتظار" بعد التأكيد مالوش معنى.
 */
fun NavGraphBuilder.verifyPendingDestination(
    navController: NavController,
    dependencies: VerifyFeatureDependencies
) {
    composable(
        route = AppRoutes.VERIFY_PENDING,
        arguments = listOf(navArgument(AppRoutes.VERIFY_EMAIL_ARG) { type = NavType.StringType })
    ) { entry ->
        val email = entry.arguments?.getString(AppRoutes.VERIFY_EMAIL_ARG).orEmpty()
        val factory = remember(dependencies, email) {
            VerifyViewModelFactory(
                authRepository = dependencies.authRepository,
                email = email,
                sessionRepository = dependencies.sessionRepository,
                pendingRegistrationStore = dependencies.pendingRegistrationStore
            )
        }
        val viewModel: VerifyViewModel = viewModel(factory = factory)

        VerifyScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            // بعد التأكيد الجلسة بتبقى محفوظة، فبنروح للتطبيق على طول بدل ما
            // نعيد تسجيل الدخول تاني (المستخدم دخل بالباسورد المحفوظ).
            onVerified = {
                navController.navigate(AppRoutes.MAIN) {
                    popUpTo(AppRoutes.VERIFY_PENDING) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}

/** شاشة ٠٦ — بعد التأكيد. زر "متابعة إلى المجتمع" بيروح للتغذية. */
fun NavGraphBuilder.verifyConfirmedDestination(
    navController: NavController,
    dependencies: VerifyFeatureDependencies
) {
    composable(
        route = AppRoutes.VERIFY_CONFIRMED,
        arguments = listOf(navArgument(AppRoutes.VERIFY_EMAIL_ARG) { type = NavType.StringType })
    ) { entry ->
        val email = entry.arguments?.getString(AppRoutes.VERIFY_EMAIL_ARG).orEmpty()
        val factory = remember(dependencies, email) {
            VerifiedViewModelFactory(authRepository = dependencies.authRepository, email = email)
        }
        val viewModel: VerifiedViewModel = viewModel(factory = factory)

        VerifyConfirmedScreenRoute(
            viewModel = viewModel,
            onClose = {
                navController.navigate(AppRoutes.MAIN) {
                    popUpTo(AppRoutes.VERIFY_CONFIRMED) { inclusive = true }
                    launchSingleTop = true
                }
            },
            onContinue = {
                navController.navigate(AppRoutes.MAIN) {
                    popUpTo(AppRoutes.VERIFY_CONFIRMED) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}
