package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة شاشة ٣٢.
 *
 * [dialogOpen] بيفتح حوار "إضافة وظيفة حالية" (التصميم مبيعرضش شاشة إدخال)،
 * و[notice] إشعار قصير بعد التحديث.
 */
data class CareerUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val history: CareerHistory? = null,
    val dialogOpen: Boolean = false,
    val pastRoleDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
    val actionError: AppError? = null,
    val notice: Boolean = false
) {
    val hasHistory: Boolean get() = history?.entries?.isNotEmpty() == true
}

/** ViewModel المسار الوظيفي — قراءة + أمر واحد لتحديث الوظيفة الحالية. */
class CareerViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(CareerUiState())
    val state: StateFlow<CareerUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = profileRepository.loadCareer()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, history = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onAddCurrentClick() {
        mutableState.update { it.copy(dialogOpen = true) }
    }

    fun onDialogDismiss() {
        mutableState.update { it.copy(dialogOpen = false) }
    }

    fun onAddPastClick() {
        mutableState.update { it.copy(pastRoleDialogOpen = true) }
    }

    fun onPastDialogDismiss() {
        mutableState.update { it.copy(pastRoleDialogOpen = false) }
    }

    /** [values] = العنوان، جهة العمل، سنة البداية، سنة النهاية (بالترتيب). */
    fun onPastDialogConfirm(values: List<String>) {
        if (values.size < 4 || mutableState.value.isSaving) return
        val startYear = values[2].trim().toIntOrNull() ?: return
        val endYear = values[3].trim().toIntOrNull() ?: return
        if (endYear < startYear) {
            mutableState.update {
                it.copy(
                    pastRoleDialogOpen = false,
                    actionError = AppError.Validation(YEAR_RANGE_CODE)
                )
            }
            return
        }

        mutableState.update {
            it.copy(pastRoleDialogOpen = false, isSaving = true, actionError = null)
        }

        viewModelScope.launch {
            when (val result = profileRepository.addPastRole(
                title = values[0],
                organization = values[1],
                startYear = startYear,
                endYear = endYear
            )) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isSaving = false, history = result.value)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, actionError = result.error)
                }
            }
        }
    }

    /** [values] = العنوان، جهة العمل، سنة البداية (بالترتيب). */
    fun onDialogConfirm(values: List<String>) {
        if (values.size < 3 || mutableState.value.isSaving) return
        val startYear = values[2].trim().toIntOrNull() ?: return

        mutableState.update {
            it.copy(dialogOpen = false, isSaving = true, actionError = null)
        }

        viewModelScope.launch {
            val result = profileRepository.setCurrentJob(
                title = values[0],
                organization = values[1],
                startYear = startYear
            )
            when (result) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isSaving = false, history = result.value, notice = true)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, actionError = result.error)
                }
            }
        }
    }

    fun onNoticeShown() {
        mutableState.update { it.copy(notice = false) }
    }

    private companion object {
        /** نفس كود التحقق المحلي في المستودع الحقيقي. */
        const val YEAR_RANGE_CODE = "INVALID_DATE_RANGE"
    }
}
