package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة لوحة هيئة التدريس (٣٨). */
data class FacultyDashboardUiState(
    val isLoading: Boolean = true,
    val profile: FacultyProfile? = null,
    val error: AppError? = null,
    val isEmpty: Boolean = false
)

/** ViewModel لوحة هيئة التدريس — تحميل واحد للسجل. */
class FacultyDashboardViewModel(
    private val facultyRepository: FacultyRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(FacultyDashboardUiState())
    val state: StateFlow<FacultyDashboardUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null, isEmpty = false) }

        viewModelScope.launch {
            when (val result = facultyRepository.loadProfile()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, profile = result.value, error = null, isEmpty = false)
                }

                is AppResult.Failure -> mutableState.update {
                    val missingRecord = result.error is AppError.NotFound
                    it.copy(
                        isLoading = false,
                        profile = null,
                        error = result.error.takeUnless { missingRecord },
                        isEmpty = missingRecord
                    )
                }
            }
        }
    }

    fun retry() = load()
}
