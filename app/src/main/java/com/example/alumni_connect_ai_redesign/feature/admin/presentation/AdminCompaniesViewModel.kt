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
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany
import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits

sealed interface AdminCompaniesEvent {
    data object Decided : AdminCompaniesEvent
    data class Failed(val error: AppError) : AdminCompaniesEvent
}

data class AdminCompaniesUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val queue: List<ReviewCompany> = emptyList(),
    val index: Int = 0,
    val decision: CompanyDecision = CompanyDecision.VERIFY,
    val reason: String = "",
    val reasonError: ReasonError? = null,
    val isSubmitting: Boolean = false
) {
    val current: ReviewCompany? get() = queue.getOrNull(index)
}

/**
 * مراجعة الشركات (٥٢): شركة في كل مرة ("١ / ٣")، قرار + سبب إلزامي. السبب والقرار في
 * [SavedStateHandle]. القرار بيرجّع الطابور الباقي، والإرسال بيتمنع وهو شغّال.
 */
class AdminCompaniesViewModel(
    private val repository: AdminCompanyReviewRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        AdminCompaniesUiState(
            decision = savedState.get<String>(KEY_DECISION)
                ?.let { name -> CompanyDecision.entries.firstOrNull { it.name == name } }
                ?: CompanyDecision.VERIFY,
            reason = savedState.get<String>(KEY_REASON).orEmpty()
        )
    )
    val state: StateFlow<AdminCompaniesUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminCompaniesEvent>(Channel.BUFFERED)
    val events: Flow<AdminCompaniesEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadQueue()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, queue = result.value, index = 0)
                }
                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()

    fun onDecision(decision: CompanyDecision) {
        savedState[KEY_DECISION] = decision.name
        mutableState.update { it.copy(decision = decision) }
    }

    fun onReason(value: String) {
        savedState[KEY_REASON] = value
        mutableState.update { it.copy(reason = value, reasonError = null) }
    }

    /** عدّاد "١ / ٣": الضغط عليه بينقل للشركة اللي بعدها وبيلف (مستنتج، الإطار مفيهوش أسهم). */
    fun next() {
        mutableState.update {
            if (it.queue.size < 2) it else it.copy(index = (it.index + 1) % it.queue.size)
        }
    }

    fun submit() {
        val current = mutableState.value
        val company = current.current ?: return
        if (current.isSubmitting) return

        val error = AdminReasonRules.validate(current.reason, AdminReasonLimits.DECISION_MIN)
        if (error != null) {
            mutableState.update { it.copy(reasonError = error) }
            return
        }

        mutableState.update { it.copy(isSubmitting = true, reasonError = null) }
        viewModelScope.launch {
            when (val result = repository.decide(company.id, current.decision, current.reason.trim())) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_REASON)
                    mutableState.update {
                        it.copy(
                            isSubmitting = false,
                            queue = result.value,
                            index = it.index.coerceAtMost((result.value.size - 1).coerceAtLeast(0)),
                            reason = ""
                        )
                    }
                    eventChannel.send(AdminCompaniesEvent.Decided)
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(AdminCompaniesEvent.Failed(result.error))
                }
            }
        }
    }

    private companion object {
        const val KEY_DECISION = "company_decision"
        const val KEY_REASON = "company_reason"
    }
}
