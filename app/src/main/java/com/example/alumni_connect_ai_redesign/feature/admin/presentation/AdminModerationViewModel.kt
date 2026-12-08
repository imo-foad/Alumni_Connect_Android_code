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
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules

enum class ModerationTab { QUEUE, LOG }

/** الإجراء اللي مستني سبب: إجراء على بلاغ، أو استعادة لمحتوى مخفي. */
sealed interface PendingModeration {
    data class Act(val reportId: String, val action: ModerationAction) : PendingModeration
    data class Restore(val entryId: String) : PendingModeration
}

sealed interface AdminModerationEvent {
    data object Acted : AdminModerationEvent
    data object Restored : AdminModerationEvent
    data class Failed(val error: AppError) : AdminModerationEvent
}

data class AdminModerationUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val tab: ModerationTab = ModerationTab.QUEUE,
    val queue: List<ModerationReport> = emptyList(),
    val log: List<ModerationLogEntry> = emptyList(),
    val pending: PendingModeration? = null,
    val reason: String = "",
    val reasonError: ReasonError? = null,
    val isSubmitting: Boolean = false
)

/**
 * الإشراف (٥٤): اختيار إخفاء أو تجاهل (أو استعادة من السجل) بيفتح خطوة السبب أولًا، ومفيش
 * تنفيذ قبل سبب صحيح (٥-١٠٠٠ حرف). السبب في [SavedStateHandle].
 */
class AdminModerationViewModel(
    private val repository: AdminModerationRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(AdminModerationUiState(reason = savedState.get<String>(KEY_REASON).orEmpty()))
    val state: StateFlow<AdminModerationUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminModerationEvent>(Channel.BUFFERED)
    val events: Flow<AdminModerationEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val queue = repository.loadQueue()
            val log = repository.loadLog()
            when {
                queue is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = queue.error) }
                log is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = log.error) }
                else -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        queue = (queue as AppResult.Success).value,
                        log = (log as AppResult.Success).value
                    )
                }
            }
        }
    }

    fun retry() = load()

    fun onTab(tab: ModerationTab) {
        mutableState.update { it.copy(tab = tab, pending = null, reasonError = null) }
    }

    fun startAction(reportId: String, action: ModerationAction) {
        if (mutableState.value.isSubmitting) return
        mutableState.update { it.copy(pending = PendingModeration.Act(reportId, action), reasonError = null) }
    }

    fun startRestore(entryId: String) {
        if (mutableState.value.isSubmitting) return
        mutableState.update { it.copy(pending = PendingModeration.Restore(entryId), reasonError = null) }
    }

    fun cancelPending() {
        mutableState.update { it.copy(pending = null, reasonError = null) }
    }

    fun onReason(value: String) {
        savedState[KEY_REASON] = value
        mutableState.update { it.copy(reason = value, reasonError = null) }
    }

    fun confirm() {
        val current = mutableState.value
        val pending = current.pending ?: return
        if (current.isSubmitting) return

        val error = AdminReasonRules.validate(current.reason, AdminReasonLimits.MODERATION_MIN)
        if (error != null) {
            mutableState.update { it.copy(reasonError = error) }
            return
        }

        mutableState.update { it.copy(isSubmitting = true, reasonError = null) }
        val reason = current.reason.trim()
        viewModelScope.launch {
            when (pending) {
                is PendingModeration.Act -> when (val result = repository.act(pending.reportId, pending.action, reason)) {
                    is AppResult.Success -> {
                        // السجل بيتحمّل تاني عشان الإجراء الجديد يظهر فيه.
                        val log = repository.loadLog()
                        finish(queue = result.value, log = (log as? AppResult.Success)?.value)
                        eventChannel.send(AdminModerationEvent.Acted)
                    }
                    is AppResult.Failure -> fail(result.error)
                }

                is PendingModeration.Restore -> when (val result = repository.restore(pending.entryId, reason)) {
                    is AppResult.Success -> {
                        finish(queue = null, log = result.value)
                        eventChannel.send(AdminModerationEvent.Restored)
                    }
                    is AppResult.Failure -> fail(result.error)
                }
            }
        }
    }

    private fun finish(queue: List<ModerationReport>?, log: List<ModerationLogEntry>?) {
        savedState.remove<String>(KEY_REASON)
        mutableState.update {
            it.copy(
                isSubmitting = false,
                pending = null,
                reason = "",
                queue = queue ?: it.queue,
                log = log ?: it.log
            )
        }
    }

    private suspend fun fail(error: AppError) {
        mutableState.update { it.copy(isSubmitting = false) }
        eventChannel.send(AdminModerationEvent.Failed(error))
    }

    private companion object {
        const val KEY_REASON = "moderation_reason"
    }
}
