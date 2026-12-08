package com.example.alumni_connect_ai_redesign.feature.program.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة شاشة تفاصيل البرنامج (١٥ و١٦). */
data class ProgramDetailUiState(
    val isLoading: Boolean = true,
    val detail: ProgramDetail? = null,
    val error: AppError? = null
)

/**
 * ViewModel تفاصيل البرنامج.
 *
 * الشاشة مالهاش إجراء تعديل: حالة التسجيل بتيجي من المستودع، والزرار السفلي
 * معطّل زي المستند في الحالتين. الإلغاء مكانه شاشة تسجيلي (١٧ و١٨).
 */
class ProgramDetailViewModel(
    private val programRepository: ProgramRepository,
    private val programId: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(ProgramDetailUiState())
    val state: StateFlow<ProgramDetailUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = programRepository.loadProgram(programId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, detail = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, detail = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()
}
