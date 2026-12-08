package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة لوحة الشركة (٣٩/٤٠). [hasNoCompany] لما الهوية "شركة" بس مفيش شركة
 * لسه (NotFound) — الشاشة بتعرض إنشاء شركة.
 */
data class CompanyDashboardUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val dashboard: CompanyDashboard? = null,
    val hasNoCompany: Boolean = false
)

class CompanyDashboardViewModel(
    private val companyRepository: CompanyRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(CompanyDashboardUiState())
    val state: StateFlow<CompanyDashboardUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = companyRepository.loadDashboard()) {
                is AppResult.Success -> mutableState.value =
                    CompanyDashboardUiState(isLoading = false, dashboard = result.value)

                is AppResult.Failure -> mutableState.value =
                    if (result.error is AppError.NotFound) {
                        CompanyDashboardUiState(isLoading = false, hasNoCompany = true)
                    } else {
                        CompanyDashboardUiState(isLoading = false, error = result.error)
                    }
            }
        }
    }

    fun retry() = load()
}
