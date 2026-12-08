package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.AdminDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val dashboard: AdminDashboard? = null
)

/** لوحة الإدارة (٥١): قراءة بس. السيرفر هو اللي بيتحقق إن الحساب أدمن. */
class AdminDashboardViewModel(
    private val repository: AdminDashboardRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(AdminDashboardUiState())
    val state: StateFlow<AdminDashboardUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadDashboard()) {
                is AppResult.Success -> mutableState.update { it.copy(isLoading = false, dashboard = result.value) }
                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()
}
