package com.example.alumni_connect_ai_redesign.feature.entry.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination

/** شاشة قرار الدخول: مؤشر تحميل قصير، أو خطأ بإعادة محاولة. التنقّل من الـ navigation. */
@Composable
fun EntryScreenRoute(
    viewModel: EntryViewModel,
    onGo: (EntryDestination) -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is EntryEvent.Go -> onGo(event.destination)
            }
        }
    }

    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier.fillMaxSize().background(palette.card),
        contentAlignment = Alignment.Center
    ) {
        val error = state.error
        if (error != null) {
            AppErrorView(error = error, onRetry = viewModel::retry)
        } else {
            AppLoadingIndicator()
        }
    }
}
