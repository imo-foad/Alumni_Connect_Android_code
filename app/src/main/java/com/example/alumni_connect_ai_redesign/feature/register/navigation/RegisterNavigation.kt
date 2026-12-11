package com.example.alumni_connect_ai_redesign.feature.register.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.register.di.RegisterFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.register.presentation.RegisterScreenRoute
import com.example.alumni_connect_ai_redesign.feature.register.presentation.RegisterViewModel
import com.example.alumni_connect_ai_redesign.feature.register.presentation.RegisterViewModelFactory

/**
 * تسجيل شاشة التسجيل في الـ NavHost.
 *
 * بعد النجاح بنروح لشاشة ٠٥ (بانتظار فتح رابط التأكيد) ومعانا البريد اللي
 * اتسجّل بيه، ونشيل شاشة التسجيل من الـ back stack، لأن الحساب اتعمل خلاص
 * والرجوع ليه مالوش معنى.
 */
fun NavGraphBuilder.registerDestination(
    navController: NavController,
    dependencies: RegisterFeatureDependencies
) {
    composable(AppRoutes.REGISTER) {
        val factory = remember(dependencies) {
            RegisterViewModelFactory(
                authRepository = dependencies.authRepository,
                pendingRegistrationStore = dependencies.pendingRegistrationStore
            )
        }
        val viewModel: RegisterViewModel = viewModel(factory = factory)

        RegisterScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() },
            onCreated = { email ->
                navController.navigate(AppRoutes.verifyPending(email)) {
                    popUpTo(AppRoutes.REGISTER) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}
