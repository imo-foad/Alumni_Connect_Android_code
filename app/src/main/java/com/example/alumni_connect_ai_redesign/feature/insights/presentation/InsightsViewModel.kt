package com.example.alumni_connect_ai_redesign.feature.insights.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights
import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة شاشة الرؤى المهنية (٢٠). */
data class InsightsUiState(
    val isLoading: Boolean = true,
    val insights: CareerInsights? = null,
    val error: AppError? = null
) {
    val isEmpty: Boolean
        get() {
            val value = insights ?: return false
            return !isLoading && error == null && value.gaps.isEmpty() && value.demand.isEmpty()
        }
}

/** ViewModel الرؤى المهنية — تحميل واحد لكل أرقام الشاشة. */
class InsightsViewModel(
    private val insightRepository: InsightRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(InsightsUiState())
    val state: StateFlow<InsightsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = insightRepository.loadInsights()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, insights = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, insights = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()
}
