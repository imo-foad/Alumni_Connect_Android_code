package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityFieldError
import com.example.alumni_connect_ai_redesign.domain.model.DeadlineText
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityRules
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.feature.company.domain.CompanyOpportunityValidation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** وضع النموذج: إنشاء (٤٦/٤٧)، تعديل وظيفة، أو عرض فقط (تدريب داخلي أو مقفولة أو مشاهد). */
enum class OpportunityFormMode { CREATE, EDIT, VIEW }

sealed interface CompanyOpportunityFormEvent {
    data object SavedDraft : CompanyOpportunityFormEvent
    data object Published : CompanyOpportunityFormEvent
    data object Updated : CompanyOpportunityFormEvent
}

data class CompanyOpportunityFormUiState(
    val isLoading: Boolean = true,
    val loadError: AppError? = null,
    val access: CompanyAccess? = null,
    val mode: OpportunityFormMode = OpportunityFormMode.CREATE,
    val draft: CompanyOpportunityDraft = CompanyOpportunityDraft(),
    val fieldErrors: Set<CompanyOpportunityFieldError> = emptySet(),
    val isSubmitting: Boolean = false,
    val submitError: AppError? = null
) {
    /** زر "نشر": JOB فقط، شركة موثّقة، ومفيش أخطاء تحقق ظاهرة (إطار ٤٧). */
    val canPublish: Boolean
        get() = mode == OpportunityFormMode.CREATE && access != null &&
            OpportunityRules.canPublishNew(draft.kind, access) &&
            fieldErrors.isEmpty() && !isSubmitting

    val canSave: Boolean get() = mode != OpportunityFormMode.VIEW && !isSubmitting
}

/**
 * نموذج الفرصة. [opportunityId] null = إنشاء. المسودة في [SavedStateHandle].
 * التدريب الداخلي بيتحفظ مسودة بس، ولما يتفتح موجود بيبقى عرض فقط.
 */
class CompanyOpportunityFormViewModel(
    private val opportunityRepository: CompanyOpportunityRepository,
    private val accessRepository: CompanyAccessRepository,
    private val savedState: SavedStateHandle,
    private val opportunityId: String?
) : ViewModel() {

    private val mutableState = MutableStateFlow(CompanyOpportunityFormUiState(draft = restoreDraft()))
    val state: StateFlow<CompanyOpportunityFormUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<CompanyOpportunityFormEvent>(Channel.BUFFERED)
    val events: Flow<CompanyOpportunityFormEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            val access = when (val result = accessRepository.loadAccess()) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, loadError = result.error) }
                    return@launch
                }
            }
            if (opportunityId == null) {
                mutableState.update { it.copy(isLoading = false, access = access, mode = OpportunityFormMode.CREATE) }
                return@launch
            }
            when (val result = opportunityRepository.loadOpportunity(opportunityId)) {
                is AppResult.Success -> {
                    val opportunity = result.value
                    val mode = if (OpportunityRules.canEdit(opportunity, access)) {
                        OpportunityFormMode.EDIT
                    } else {
                        OpportunityFormMode.VIEW
                    }
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            access = access,
                            mode = mode,
                            draft = if (savedState.contains(KEY_TITLE)) it.draft else draftOf(opportunity)
                        )
                    }
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, loadError = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onKindChange(kind: OpportunityKind) {
        if (mutableState.value.mode != OpportunityFormMode.CREATE) return
        savedState[KEY_KIND] = kind.name
        mutableState.update { it.copy(draft = it.draft.copy(kind = kind), fieldErrors = emptySet()) }
    }

    fun onTitleChange(value: String) = edit(KEY_TITLE, value) { copy(title = value) }
    fun onDescriptionChange(value: String) = edit(KEY_DESCRIPTION, value) { copy(description = value) }
    fun onDeadlineChange(value: String) = edit(KEY_DEADLINE, value) { copy(deadlineText = value) }

    fun onRequiresCvChange(value: Boolean) {
        if (mutableState.value.mode == OpportunityFormMode.VIEW) return
        savedState[KEY_REQUIRES_CV] = value
        mutableState.update { it.copy(draft = it.draft.copy(requiresCv = value)) }
    }

    /** "حفظ كمسودة" في الإنشاء، و"حفظ التعديل" في التعديل. */
    fun save() {
        val current = mutableState.value
        if (!current.canSave) return
        submit(current, publish = false)
    }

    /** "نشر": زر مقفول لو [CompanyOpportunityFormUiState.canPublish] false. */
    fun publish() {
        val current = mutableState.value
        if (!current.canPublish) return
        submit(current, publish = true)
    }

    private fun submit(current: CompanyOpportunityFormUiState, publish: Boolean) {
        val errors = CompanyOpportunityValidation.validate(current.draft)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(fieldErrors = errors) }
            return
        }
        mutableState.update { it.copy(isSubmitting = true, fieldErrors = emptySet(), submitError = null) }
        viewModelScope.launch {
            val result = if (opportunityId == null) {
                opportunityRepository.createOpportunity(current.draft, publish)
            } else {
                opportunityRepository.updateOpportunity(opportunityId, current.draft)
            }
            when (result) {
                is AppResult.Success -> {
                    clearSaved()
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(
                        when {
                            opportunityId != null -> CompanyOpportunityFormEvent.Updated
                            publish -> CompanyOpportunityFormEvent.Published
                            else -> CompanyOpportunityFormEvent.SavedDraft
                        }
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSubmitting = false, submitError = result.error)
                }
            }
        }
    }

    private fun edit(key: String, saved: String, change: CompanyOpportunityDraft.() -> CompanyOpportunityDraft) {
        if (mutableState.value.mode == OpportunityFormMode.VIEW) return
        savedState[key] = saved
        mutableState.update {
            it.copy(draft = it.draft.change(), fieldErrors = emptySet(), submitError = null)
        }
    }

    private fun draftOf(opportunity: CompanyOpportunity) = CompanyOpportunityDraft(
        kind = opportunity.kind,
        title = opportunity.title,
        description = opportunity.description,
        deadlineText = opportunity.deadlineEpochMillis?.let { DeadlineText.format(it) }.orEmpty(),
        requiresCv = opportunity.requiresCv
    )

    private fun restoreDraft() = CompanyOpportunityDraft(
        kind = savedState.get<String>(KEY_KIND)
            ?.let { name -> OpportunityKind.entries.firstOrNull { it.name == name } }
            ?: OpportunityKind.JOB,
        title = savedState.get<String>(KEY_TITLE).orEmpty(),
        description = savedState.get<String>(KEY_DESCRIPTION).orEmpty(),
        deadlineText = savedState.get<String>(KEY_DEADLINE).orEmpty(),
        requiresCv = savedState.get<Boolean>(KEY_REQUIRES_CV) ?: false
    )

    private fun clearSaved() {
        listOf(KEY_KIND, KEY_TITLE, KEY_DESCRIPTION, KEY_DEADLINE).forEach { savedState.remove<String>(it) }
        savedState.remove<Boolean>(KEY_REQUIRES_CV)
    }

    private companion object {
        const val KEY_KIND = "opp_kind"
        const val KEY_TITLE = "opp_title"
        const val KEY_DESCRIPTION = "opp_description"
        const val KEY_DEADLINE = "opp_deadline"
        const val KEY_REQUIRES_CV = "opp_requires_cv"
    }
}
