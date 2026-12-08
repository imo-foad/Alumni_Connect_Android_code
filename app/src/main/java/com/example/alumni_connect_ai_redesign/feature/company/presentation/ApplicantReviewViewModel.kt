package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantDetail
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ApplicantReviewEvent {
    data object Saved : ApplicantReviewEvent
    data class Failed(val error: AppError) : ApplicantReviewEvent
}

data class ApplicantReviewUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val detail: ApplicantDetail? = null,
    val selected: ApplicantStatus? = null,
    val isSaving: Boolean = false
) {
    private val changed: Boolean get() = detail != null && selected != null && selected != detail.status

    /** الانتقال المختار مش مسموح من الحالة الحالية (السيرفر هو اللي بيحدد). */
    val selectionNotAllowed: Boolean
        get() = changed && detail?.canDecide == true && selected !in (detail?.allowedNext ?: emptySet())

    val canSave: Boolean
        get() = changed && !isSaving && selected?.let { detail?.canMoveTo(it) } == true
}

/**
 * مراجعة متقدم (٥٠). القرار المختار في [SavedStateHandle]، والحفظ بيتمنع وهو
 * شغّال، والمشاهد للقراءة فقط (`canDecide` من السيرفر).
 */
class ApplicantReviewViewModel(
    private val applicantRepository: ApplicantRepository,
    private val savedState: SavedStateHandle,
    private val applicantId: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(ApplicantReviewUiState())
    val state: StateFlow<ApplicantReviewUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<ApplicantReviewEvent>(Channel.BUFFERED)
    val events: Flow<ApplicantReviewEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = applicantRepository.loadApplicant(applicantId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, detail = result.value, selected = restoreSelection(result.value))
                }

                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()

    fun onSelect(status: ApplicantStatus) {
        if (mutableState.value.detail?.canDecide != true) return
        savedState[KEY_SELECTED] = status.name
        mutableState.update { it.copy(selected = status) }
    }

    fun save() {
        val current = mutableState.value
        val target = current.selected ?: return
        if (!current.canSave) return

        mutableState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = applicantRepository.decide(applicantId, target)) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_SELECTED)
                    mutableState.update {
                        it.copy(isSaving = false, detail = result.value, selected = result.value.status)
                    }
                    eventChannel.send(ApplicantReviewEvent.Saved)
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSaving = false) }
                    eventChannel.send(ApplicantReviewEvent.Failed(result.error))
                }
            }
        }
    }

    private fun restoreSelection(detail: ApplicantDetail): ApplicantStatus =
        savedState.get<String>(KEY_SELECTED)
            ?.let { name -> ApplicantStatus.entries.firstOrNull { it.name == name } }
            ?: detail.status

    private companion object {
        const val KEY_SELECTED = "decision_selected"
    }
}
