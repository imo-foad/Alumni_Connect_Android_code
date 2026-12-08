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
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.model.UserIdError
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminUserIdRules

sealed interface AdminPermissionsEvent {
    data class Done(val action: AdminGrantAction) : AdminPermissionsEvent
    data class Failed(val error: AppError) : AdminPermissionsEvent
}

data class AdminPermissionsUiState(
    val userId: String = "",
    val reason: String = "",
    val userIdError: UserIdError? = null,
    val reasonError: ReasonError? = null,
    /** سحب الصلاحية مستني تأكيد؛ المنح بيتنفذ على طول. */
    val confirmingRevoke: Boolean = false,
    val isSubmitting: Boolean = false
)

/** منح وسحب صلاحية الأدمن (٥٧). المعرّف UUID والسبب ٨-١٠٠٠ حرف، والسحب بتأكيد. الحقول في [SavedStateHandle]. */
class AdminPermissionsViewModel(
    private val repository: AdminPermissionRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        AdminPermissionsUiState(
            userId = savedState.get<String>(KEY_USER_ID).orEmpty(),
            reason = savedState.get<String>(KEY_REASON).orEmpty()
        )
    )
    val state: StateFlow<AdminPermissionsUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminPermissionsEvent>(Channel.BUFFERED)
    val events: Flow<AdminPermissionsEvent> = eventChannel.receiveAsFlow()

    fun onUserId(value: String) {
        savedState[KEY_USER_ID] = value
        mutableState.update { it.copy(userId = value, userIdError = null) }
    }

    fun onReason(value: String) {
        savedState[KEY_REASON] = value
        mutableState.update { it.copy(reason = value, reasonError = null) }
    }

    fun grant() {
        if (validate()) submit(AdminGrantAction.GRANT)
    }

    fun revoke() {
        if (validate()) mutableState.update { it.copy(confirmingRevoke = true) }
    }

    fun dismissConfirm() {
        mutableState.update { it.copy(confirmingRevoke = false) }
    }

    fun confirmRevoke() = submit(AdminGrantAction.REVOKE)

    private fun validate(): Boolean {
        val current = mutableState.value
        if (current.isSubmitting) return false
        val idError = AdminUserIdRules.validate(current.userId)
        val reasonError = AdminReasonRules.validate(current.reason, AdminReasonLimits.PERMISSION_MIN)
        mutableState.update { it.copy(userIdError = idError, reasonError = reasonError) }
        return idError == null && reasonError == null
    }

    private fun submit(action: AdminGrantAction) {
        val current = mutableState.value
        if (current.isSubmitting) return

        mutableState.update { it.copy(isSubmitting = true, confirmingRevoke = false) }
        viewModelScope.launch {
            when (val result = repository.setAdmin(action, current.userId.trim(), current.reason.trim())) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_USER_ID)
                    savedState.remove<String>(KEY_REASON)
                    mutableState.update { it.copy(isSubmitting = false, userId = "", reason = "") }
                    eventChannel.send(AdminPermissionsEvent.Done(result.value.action))
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(AdminPermissionsEvent.Failed(result.error))
                }
            }
        }
    }

    private companion object {
        const val KEY_USER_ID = "grant_user_id"
        const val KEY_REASON = "grant_reason"
    }
}
