package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules

sealed interface AdminDeletionsEvent {
    data class Decided(val decision: DeletionDecision) : AdminDeletionsEvent
    data class Failed(val error: AppError) : AdminDeletionsEvent
}

data class AdminDeletionsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val requests: List<DeletionRequest> = emptyList(),
    val selectedId: String? = null,
    val note: String = "",
    val noteError: ReasonError? = null,
    /** الموافقة على الحذف مستنية تأكيد؛ الرفض بيتنفذ على طول. */
    val confirming: Boolean = false,
    val isSubmitting: Boolean = false
)

/**
 * طلبات حذف الحساب (٥٦): اختيار طلب، ملاحظة ٨-١٠٠٠ حرف، وبعدين موافقة (بتأكيد، لأنها حذف
 * حساب ومش بيتراجع عنها) أو رفض. الملاحظة في [SavedStateHandle].
 */
class AdminDeletionsViewModel(
    private val repository: AdminDeletionRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(AdminDeletionsUiState(note = savedState.get<String>(KEY_NOTE).orEmpty()))
    val state: StateFlow<AdminDeletionsUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminDeletionsEvent>(Channel.BUFFERED)
    val events: Flow<AdminDeletionsEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadRequests()) {
                is AppResult.Success -> mutableState.update { it.copy(isLoading = false, requests = result.value) }
                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()

    fun select(requestId: String) {
        mutableState.update { it.copy(selectedId = if (it.selectedId == requestId) null else requestId) }
    }

    fun onNote(value: String) {
        savedState[KEY_NOTE] = value
        mutableState.update { it.copy(note = value, noteError = null) }
    }

    fun requestDecision(decision: DeletionDecision) {
        val current = mutableState.value
        if (current.isSubmitting || current.selectedId == null) return

        val error = AdminReasonRules.validate(current.note, AdminReasonLimits.DELETION_MIN)
        if (error != null) {
            mutableState.update { it.copy(noteError = error) }
            return
        }
        if (decision == DeletionDecision.APPROVE) {
            mutableState.update { it.copy(confirming = true, noteError = null) }
        } else {
            submit(decision)
        }
    }

    fun dismissConfirm() {
        mutableState.update { it.copy(confirming = false) }
    }

    fun confirmApprove() = submit(DeletionDecision.APPROVE)

    private fun submit(decision: DeletionDecision) {
        val current = mutableState.value
        val id = current.selectedId ?: return
        if (current.isSubmitting) return

        mutableState.update { it.copy(isSubmitting = true, confirming = false, noteError = null) }
        viewModelScope.launch {
            when (val result = repository.decide(id, decision, current.note.trim())) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_NOTE)
                    mutableState.update {
                        it.copy(isSubmitting = false, requests = result.value, selectedId = null, note = "")
                    }
                    eventChannel.send(AdminDeletionsEvent.Decided(decision))
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(AdminDeletionsEvent.Failed(result.error))
                }
            }
        }
    }

    private companion object {
        const val KEY_NOTE = "deletion_note"
    }
}
