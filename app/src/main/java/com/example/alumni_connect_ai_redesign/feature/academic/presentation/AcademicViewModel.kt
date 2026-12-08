package com.example.alumni_connect_ai_redesign.feature.academic.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة شاشة المعلومات الأكاديمية (٣٤). مفيش أي حالة تعديل — الشاشة للقراءة فقط. */
data class AcademicUiState(
    val isLoading: Boolean = true,
    val record: AcademicRecord? = null,
    val error: AppError? = null
)

/** ViewModel المعلومات الأكاديمية — تحميل واحد. */
class AcademicViewModel(
    private val academicRepository: AcademicRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(AcademicUiState())
    val state: StateFlow<AcademicUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = academicRepository.loadAcademicRecord()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, record = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, record = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()
}
