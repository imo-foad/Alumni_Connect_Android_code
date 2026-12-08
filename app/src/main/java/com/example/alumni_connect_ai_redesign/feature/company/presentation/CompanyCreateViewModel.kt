package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyFieldError
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import com.example.alumni_connect_ai_redesign.feature.company.domain.CompanyValidation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CompanyCreateEvent {
    data object Created : CompanyCreateEvent
}

/** حالة نموذج إنشاء شركة (إطار ٤١). */
data class CompanyCreateUiState(
    val draft: CompanyDraft = CompanyDraft(),
    val fieldErrors: Set<CompanyFieldError> = emptySet(),
    val isSubmitting: Boolean = false,
    val error: AppError? = null
)

/** المسودة في [SavedStateHandle]، والإرسال بيتمنع وهو شغّال، والتحقق في [CompanyValidation]. */
class CompanyCreateViewModel(
    private val companyRepository: CompanyRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(CompanyCreateUiState(draft = restoreDraft()))
    val state: StateFlow<CompanyCreateUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<CompanyCreateEvent>(Channel.BUFFERED)
    val events: Flow<CompanyCreateEvent> = eventChannel.receiveAsFlow()

    fun onNameChange(value: String) = edit(KEY_NAME, value) { copy(name = value) }
    fun onDescriptionChange(value: String) = edit(KEY_DESCRIPTION, value) { copy(description = value) }
    fun onWebsiteChange(value: String) = edit(KEY_WEBSITE, value) { copy(website = value) }

    fun submit() {
        val current = mutableState.value
        if (current.isSubmitting) return

        val errors = CompanyValidation.validate(current.draft)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(fieldErrors = errors) }
            return
        }

        mutableState.update { it.copy(isSubmitting = true, fieldErrors = emptySet(), error = null) }
        viewModelScope.launch {
            when (val result = companyRepository.createCompany(current.draft)) {
                is AppResult.Success -> {
                    listOf(KEY_NAME, KEY_DESCRIPTION, KEY_WEBSITE).forEach { savedState.remove<String>(it) }
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(CompanyCreateEvent.Created)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSubmitting = false, error = result.error)
                }
            }
        }
    }

    private fun edit(key: String, saved: String, change: CompanyDraft.() -> CompanyDraft) {
        savedState[key] = saved
        mutableState.update { it.copy(draft = it.draft.change(), fieldErrors = emptySet(), error = null) }
    }

    private fun restoreDraft(): CompanyDraft = CompanyDraft(
        name = savedState.get<String>(KEY_NAME).orEmpty(),
        description = savedState.get<String>(KEY_DESCRIPTION).orEmpty(),
        website = savedState.get<String>(KEY_WEBSITE).orEmpty()
    )

    private companion object {
        const val KEY_NAME = "company_name"
        const val KEY_DESCRIPTION = "company_description"
        const val KEY_WEBSITE = "company_website"
    }
}
