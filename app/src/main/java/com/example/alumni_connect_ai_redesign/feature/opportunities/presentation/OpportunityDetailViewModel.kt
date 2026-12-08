package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة تفاصيل الفرصة (الإطار ١١).
 *
 * [detail] فاضلة لحد ما التحميل يخلص، و[isSaving] بتقفل زر الحفظ وقت
 * الكتابة عشان مايتضغطش مرتين.
 */
data class OpportunityDetailUiState(
    val isLoading: Boolean = true,
    val detail: OpportunityDetail? = null,
    val error: AppError? = null,
    val isSaving: Boolean = false,
    val saveError: AppError? = null
)

/**
 * ViewModel تفاصيل الفرصة.
 *
 * بتقرأ الفرصة بالمعرّف اللي جاي من المسار، والحفظ بيمرّ على نفس المستودع
 * اللي القائمة بتستخدمه.
 */
class OpportunityDetailViewModel(
    private val opportunityRepository: OpportunityRepository,
    private val opportunityId: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(OpportunityDetailUiState())
    val state: StateFlow<OpportunityDetailUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = opportunityRepository.loadOpportunity(opportunityId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, detail = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun toggleSaved() {
        if (mutableState.value.isSaving) return
        mutableState.update { it.copy(isSaving = true, saveError = null) }

        viewModelScope.launch {
            when (val result = opportunityRepository.toggleSaved(opportunityId)) {
                is AppResult.Success -> mutableState.update { current ->
                    val detail = current.detail
                    current.copy(
                        isSaving = false,
                        detail = detail?.copy(opportunity = result.value)
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, saveError = result.error)
                }
            }
        }
    }
}
