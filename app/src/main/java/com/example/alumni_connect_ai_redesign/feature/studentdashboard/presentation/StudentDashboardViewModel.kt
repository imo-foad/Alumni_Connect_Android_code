package com.example.alumni_connect_ai_redesign.feature.studentdashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة لوحة الطالب (٣٧). */
data class StudentDashboardUiState(
    val isLoading: Boolean = true,
    val dashboard: StudentDashboard? = null,
    val error: AppError? = null
)

/** ViewModel لوحة الطالب — تحميل واحد عند الدخول. */
class StudentDashboardViewModel(
    private val studentDashboardRepository: StudentDashboardRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(StudentDashboardUiState())
    val state: StateFlow<StudentDashboardUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = studentDashboardRepository.loadDashboard()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, dashboard = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, dashboard = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()
}
