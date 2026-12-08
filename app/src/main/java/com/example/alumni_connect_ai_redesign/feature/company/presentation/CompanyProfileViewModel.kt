package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyProfile
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompanyProfileUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val profile: CompanyProfile? = null
)

/** ملف الشركة للقراءة فقط (٤٢): تحميل وإعادة محاولة، مفيش أوامر. */
class CompanyProfileViewModel(
    private val companyRepository: CompanyRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(CompanyProfileUiState())
    val state: StateFlow<CompanyProfileUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = companyRepository.loadProfile()) {
                is AppResult.Success -> mutableState.value =
                    CompanyProfileUiState(isLoading = false, profile = result.value)

                is AppResult.Failure -> mutableState.value =
                    CompanyProfileUiState(isLoading = false, error = result.error)
            }
        }
    }

    fun retry() = load()
}
