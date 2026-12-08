package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** منتقي مفتوح فوق شاشة ٣٠. */
enum class ProfessionalDialog { NONE, STATUS, LOCATION }

/**
 * حالة الملف المهني (٣٠).
 *
 * فيه نسختين من البيانات: [profile] اللي جاية من المستودع (المرجع)، و
 * [statusDraft]/[locationDraft]/[modesDraft] اللي المستخدم بيعدّل فيهم.
 * [isDirty] هي اللي بتقول فيه تغيير محتاج حفظ.
 */
data class ProfessionalUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val profile: ProfessionalProfile? = null,
    val statusDraft: EmploymentStatus = EmploymentStatus.SEEKING,
    val locationDraft: String = "",
    val modesDraft: Set<WorkMode> = emptySet(),
    val dialog: ProfessionalDialog = ProfessionalDialog.NONE,
    val isSaving: Boolean = false,
    val saveError: AppError? = null,
    val savedNotice: Boolean = false
) {
    val isDirty: Boolean
        get() {
            val source = profile ?: return false
            return statusDraft != source.employmentStatus ||
                locationDraft.trim() != source.location ||
                modesDraft != source.workModes
        }

    /** الحفظ متاح لو فيه تغيير فعلي والمدخلات صالحة. */
    val canSave: Boolean
        get() = profile != null && isDirty && !isSaving &&
            locationDraft.isNotBlank() && modesDraft.isNotEmpty()
}

/** ViewModel الملف المهني — قراءة، تعديل مسودّة، ثم أمر حفظ واحد. */
class ProfessionalViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(ProfessionalUiState())
    val state: StateFlow<ProfessionalUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = profileRepository.loadProfessional()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        profile = result.value,
                        statusDraft = result.value.employmentStatus,
                        locationDraft = result.value.location,
                        modesDraft = result.value.workModes,
                        error = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onOpenStatusDialog() {
        mutableState.update { it.copy(dialog = ProfessionalDialog.STATUS) }
    }

    fun onOpenLocationDialog() {
        mutableState.update { it.copy(dialog = ProfessionalDialog.LOCATION) }
    }

    fun onDismissDialog() {
        mutableState.update { it.copy(dialog = ProfessionalDialog.NONE) }
    }

    fun onStatusSelected(status: EmploymentStatus) {
        mutableState.update {
            it.copy(statusDraft = status, dialog = ProfessionalDialog.NONE)
        }
    }

    fun onLocationChanged(location: String) {
        mutableState.update {
            it.copy(locationDraft = location, dialog = ProfessionalDialog.NONE)
        }
    }

    /** تفضيل عمل واحد — التبديل، وبيمنع إزالة آخر تفضيل. */
    fun onToggleMode(mode: WorkMode) {
        mutableState.update { current ->
            val next = if (current.modesDraft.contains(mode)) {
                current.modesDraft - mode
            } else {
                current.modesDraft + mode
            }
            current.copy(modesDraft = next)
        }
    }

    fun onSave() {
        val current = mutableState.value
        if (!current.canSave) return
        mutableState.update { it.copy(isSaving = true, saveError = null) }

        viewModelScope.launch {
            val result = profileRepository.saveProfessional(
                employmentStatus = current.statusDraft,
                location = current.locationDraft,
                workModes = current.modesDraft
            )
            when (result) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isSaving = false,
                        profile = result.value,
                        statusDraft = result.value.employmentStatus,
                        locationDraft = result.value.location,
                        modesDraft = result.value.workModes,
                        savedNotice = true
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, saveError = result.error)
                }
            }
        }
    }

    fun onSavedNoticeShown() {
        mutableState.update { it.copy(savedNotice = false) }
    }

    /** "إلغاء": بنرجّع المسودّة لقيم المستودع. */
    fun onCancel() {
        val source = mutableState.value.profile ?: return
        mutableState.update {
            it.copy(
                statusDraft = source.employmentStatus,
                locationDraft = source.location,
                modesDraft = source.workModes,
                dialog = ProfessionalDialog.NONE
            )
        }
    }
}
