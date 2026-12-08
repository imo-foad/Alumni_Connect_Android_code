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
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules

sealed interface AdminIdentitiesEvent {
    data object Decided : AdminIdentitiesEvent
    data class Failed(val error: AppError) : AdminIdentitiesEvent
}

data class AdminIdentitiesUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val queue: List<IdentityRequest> = emptyList(),
    val decision: IdentityDecision = IdentityDecision.APPROVE,
    val reason: String = "",
    val reasonError: ReasonError? = null,
    val isSubmitting: Boolean = false
) {
    /** الطلب المعروض: أول طلب في الطابور. */
    val current: IdentityRequest? get() = queue.firstOrNull()
}

/** مراجعة الهويات التجريبية (٥٣): اعتماد أو رفض بسبب إلزامي، والهوية تجريبية مش مؤسسية. */
class AdminIdentitiesViewModel(
    private val repository: AdminIdentityReviewRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        AdminIdentitiesUiState(
            decision = savedState.get<String>(KEY_DECISION)
                ?.let { name -> IdentityDecision.entries.firstOrNull { it.name == name } }
                ?: IdentityDecision.APPROVE,
            reason = savedState.get<String>(KEY_REASON).orEmpty()
        )
    )
    val state: StateFlow<AdminIdentitiesUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminIdentitiesEvent>(Channel.BUFFERED)
    val events: Flow<AdminIdentitiesEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadQueue()) {
                is AppResult.Success -> mutableState.update { it.copy(isLoading = false, queue = result.value) }
                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()

    fun onDecision(decision: IdentityDecision) {
        savedState[KEY_DECISION] = decision.name
        mutableState.update { it.copy(decision = decision) }
    }

    fun onReason(value: String) {
        savedState[KEY_REASON] = value
        mutableState.update { it.copy(reason = value, reasonError = null) }
    }

    fun submit() {
        val current = mutableState.value
        val request = current.current ?: return
        if (current.isSubmitting) return

        val error = AdminReasonRules.validate(current.reason, AdminReasonLimits.DECISION_MIN)
        if (error != null) {
            mutableState.update { it.copy(reasonError = error) }
            return
        }

        mutableState.update { it.copy(isSubmitting = true, reasonError = null) }
        viewModelScope.launch {
            when (val result = repository.decide(request.id, current.decision, current.reason.trim())) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_REASON)
                    mutableState.update { it.copy(isSubmitting = false, queue = result.value, reason = "") }
                    eventChannel.send(AdminIdentitiesEvent.Decided)
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(AdminIdentitiesEvent.Failed(result.error))
                }
            }
        }
    }

    private companion object {
        const val KEY_DECISION = "identity_decision"
        const val KEY_REASON = "identity_reason"
    }
}
