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
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipTransferDraft
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.model.UserIdError
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminUserIdRules

sealed interface AdminOwnershipEvent {
    data object Transferred : AdminOwnershipEvent
    data class Failed(val error: AppError) : AdminOwnershipEvent
}

data class AdminOwnershipUiState(
    val kind: OwnershipKind,
    val draft: OwnershipTransferDraft = OwnershipTransferDraft(),
    val companyIdError: UserIdError? = null,
    val userIdError: UserIdError? = null,
    val reasonError: ReasonError? = null,
    val isSubmitting: Boolean = false
)

/**
 * نقل مالك الشركة أو منشئها (من زرّي "فتح" في ٥٧؛ مفيش إطار للنموذج). معرّف الشركة ومعرّف
 * المستخدم الجديد UUID والسبب ٨-١٠٠٠ حرف. المسودة في [SavedStateHandle].
 */
class AdminOwnershipViewModel(
    private val repository: AdminOwnershipRepository,
    private val savedState: SavedStateHandle,
    kind: OwnershipKind
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        AdminOwnershipUiState(
            kind = kind,
            draft = OwnershipTransferDraft(
                companyId = savedState.get<String>(KEY_COMPANY).orEmpty(),
                newUserId = savedState.get<String>(KEY_USER).orEmpty(),
                reason = savedState.get<String>(KEY_REASON).orEmpty()
            )
        )
    )
    val state: StateFlow<AdminOwnershipUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminOwnershipEvent>(Channel.BUFFERED)
    val events: Flow<AdminOwnershipEvent> = eventChannel.receiveAsFlow()

    fun onCompanyId(value: String) {
        savedState[KEY_COMPANY] = value
        mutableState.update { it.copy(draft = it.draft.copy(companyId = value), companyIdError = null) }
    }

    fun onNewUserId(value: String) {
        savedState[KEY_USER] = value
        mutableState.update { it.copy(draft = it.draft.copy(newUserId = value), userIdError = null) }
    }

    fun onReason(value: String) {
        savedState[KEY_REASON] = value
        mutableState.update { it.copy(draft = it.draft.copy(reason = value), reasonError = null) }
    }

    fun submit() {
        val current = mutableState.value
        if (current.isSubmitting) return

        val companyError = AdminUserIdRules.validate(current.draft.companyId)
        val userError = AdminUserIdRules.validate(current.draft.newUserId)
        val reasonError = AdminReasonRules.validate(current.draft.reason, AdminReasonLimits.PERMISSION_MIN)
        if (companyError != null || userError != null || reasonError != null) {
            mutableState.update {
                it.copy(companyIdError = companyError, userIdError = userError, reasonError = reasonError)
            }
            return
        }

        mutableState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = repository.transfer(current.kind, current.draft)) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_COMPANY)
                    savedState.remove<String>(KEY_USER)
                    savedState.remove<String>(KEY_REASON)
                    mutableState.update { it.copy(isSubmitting = false, draft = OwnershipTransferDraft()) }
                    eventChannel.send(AdminOwnershipEvent.Transferred)
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(AdminOwnershipEvent.Failed(result.error))
                }
            }
        }
    }

    private companion object {
        const val KEY_COMPANY = "ownership_company"
        const val KEY_USER = "ownership_user"
        const val KEY_REASON = "ownership_reason"
    }
}
