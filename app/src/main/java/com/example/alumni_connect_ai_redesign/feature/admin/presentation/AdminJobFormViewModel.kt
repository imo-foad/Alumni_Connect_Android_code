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
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobDraft
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobFieldError
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository
import com.example.alumni_connect_ai_redesign.feature.admin.domain.PlatformJobValidation

sealed interface AdminJobFormEvent {
    data class Saved(val published: Boolean) : AdminJobFormEvent
    data class Failed(val error: AppError) : AdminJobFormEvent
}

data class AdminJobFormUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val draft: PlatformJobDraft = PlatformJobDraft(),
    val fieldErrors: Set<PlatformJobFieldError> = emptySet(),
    val isSaving: Boolean = false
)

/**
 * نموذج وظيفة المنصة (من زرّي "وظيفة جديدة" و"تعديل المسودة" في ٥٥؛ مفيش إطار له). حفظ كمسودة
 * أو نشر. [jobId] لو null يبقى إنشاء، ولو موجود يبقى تعديل مسودة. المسودة في [SavedStateHandle].
 */
class AdminJobFormViewModel(
    private val repository: AdminPlatformJobRepository,
    private val savedState: SavedStateHandle,
    private val jobId: String?
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        AdminJobFormUiState(
            isEdit = jobId != null,
            isLoading = jobId != null,
            draft = PlatformJobDraft(
                title = savedState.get<String>(KEY_TITLE).orEmpty(),
                description = savedState.get<String>(KEY_DESCRIPTION).orEmpty()
            )
        )
    )
    val state: StateFlow<AdminJobFormUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminJobFormEvent>(Channel.BUFFERED)
    val events: Flow<AdminJobFormEvent> = eventChannel.receiveAsFlow()

    init {
        if (jobId != null) load(jobId)
    }

    private fun load(id: String) {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadJob(id)) {
                is AppResult.Success -> mutableState.update {
                    val restored = it.draft.title.isNotEmpty() || it.draft.description.isNotEmpty()
                    it.copy(
                        isLoading = false,
                        draft = if (restored) it.draft else PlatformJobDraft(result.value.title, result.value.description)
                    )
                }
                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() {
        if (jobId != null) load(jobId)
    }

    fun onTitle(value: String) {
        savedState[KEY_TITLE] = value
        mutableState.update { it.copy(draft = it.draft.copy(title = value), fieldErrors = emptySet()) }
    }

    fun onDescription(value: String) {
        savedState[KEY_DESCRIPTION] = value
        mutableState.update { it.copy(draft = it.draft.copy(description = value), fieldErrors = emptySet()) }
    }

    fun save(publish: Boolean) {
        val current = mutableState.value
        if (current.isSaving || current.isLoading) return

        val errors = PlatformJobValidation.validate(current.draft)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(fieldErrors = errors) }
            return
        }

        mutableState.update { it.copy(isSaving = true, fieldErrors = emptySet()) }
        viewModelScope.launch {
            val result = if (jobId == null) {
                repository.create(current.draft, publish)
            } else {
                repository.update(jobId, current.draft, publish)
            }
            when (result) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_TITLE)
                    savedState.remove<String>(KEY_DESCRIPTION)
                    mutableState.update { it.copy(isSaving = false) }
                    eventChannel.send(AdminJobFormEvent.Saved(publish))
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isSaving = false) }
                    eventChannel.send(AdminJobFormEvent.Failed(result.error))
                }
            }
        }
    }

    private companion object {
        const val KEY_TITLE = "job_title"
        const val KEY_DESCRIPTION = "job_description"
    }
}
