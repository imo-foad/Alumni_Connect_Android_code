package com.example.alumni_connect_ai_redesign.feature.entry.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.core.navigation.homeRoute
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.feature.entry.di.EntryFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.entry.presentation.EntryScreenRoute
import com.example.alumni_connect_ai_redesign.feature.entry.presentation.EntryViewModel
import com.example.alumni_connect_ai_redesign.feature.entry.presentation.EntryViewModelFactory

/** مسار قرار الدخول. بعد القرار بيتشال من الـ back stack. */
fun NavGraphBuilder.entryDestination(
    navController: NavController,
    dependencies: EntryFeatureDependencies
) {
    composable(AppRoutes.ENTRY) {
        val factory = remember(dependencies) {
            EntryViewModelFactory(dependencies.accountEntryRepository)
        }
        val viewModel: EntryViewModel = viewModel(factory = factory)

        EntryScreenRoute(
            viewModel = viewModel,
            onGo = { destination ->
                val route = when (destination) {
                    is EntryDestination.Home -> destination.kind.homeRoute()
                    EntryDestination.ChooseIdentity -> AppRoutes.IDENTITIES
                }
                navController.navigate(route) {
                    popUpTo(AppRoutes.ENTRY) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}
