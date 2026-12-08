package com.example.alumni_connect_ai_redesign.feature.apply.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository
import com.example.alumni_connect_ai_redesign.feature.apply.domain.ApplyFieldError
import com.example.alumni_connect_ai_redesign.feature.apply.domain.ApplyValidation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة شاشة التقديم (١٢).
 *
 * [errors] بتظهر بعد محاولة إرسال واحدة على الأقل، مش وانت بتكتب، عشان
 * الشاشة ما تبقاش حمراء من أول حرف.
 */
data class ApplyUiState(
    val isLoading: Boolean = true,
    val target: ApplicationTarget? = null,
    val cvDocuments: List<CvDocument> = emptyList(),
    val selectedCvId: String? = null,
    val note: String = "",
    val consentAccepted: Boolean = false,
    val errors: Set<ApplyFieldError> = emptySet(),
    val isSubmitting: Boolean = false,
    val loadError: AppError? = null,
    val submitError: AppError? = null
) {
    val requiresCv: Boolean get() = target?.requiresCv == true

    val hasCvLibrary: Boolean get() = cvDocuments.isNotEmpty()

    /** الزرار بيتقفل بس وقت الإرسال؛ التحقق بيظهر عند الضغط. */
    val canSubmit: Boolean get() = !isLoading && !isSubmitting && target != null
}

/**
 * ViewModel التقديم.
 *
 * التحميل بيجيب ملخص الفرصة ومكتبة السير مع بعض. الإرسال بيمرّ على
 * [ApplyValidation] الأول، وبعد كده على المستودع، والنجاح بيبعت حدث
 * [ApplyEvent.Submitted] بمعرّف الطلب عشان الملاحة تروح لشاشة ١٣.
 *
 * المسودة (السيرة المختارة، الملاحظة، والموافقة) بتتخزن في [SavedStateHandle]،
 * فلو النظام قتل العملية والمستخدم رجع، بيلاقي اللي كتبه زي ما هو.
 */
/** حدث لمرة واحدة: الطلب اتبعت وله معرّف للملاحة. */
sealed interface ApplyEvent {
    data class Submitted(val applicationId: String) : ApplyEvent
}

class ApplyViewModel(
    private val applicationRepository: ApplicationRepository,
    private val opportunityId: String,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        ApplyUiState(
            selectedCvId = savedState[KEY_CV_ID],
            note = savedState.get<String>(KEY_NOTE).orEmpty(),
            consentAccepted = savedState[KEY_CONSENT] ?: false
        )
    )
    val state: StateFlow<ApplyUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<ApplyEvent>(Channel.BUFFERED)
    val events: Flow<ApplyEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, loadError = null, submitError = null) }

        viewModelScope.launch {
            val target = when (val result = applicationRepository.loadTarget(opportunityId)) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, loadError = result.error) }
                    return@launch
                }
            }

            val documents = when (val result = applicationRepository.loadCvLibrary()) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, loadError = result.error) }
                    return@launch
                }
            }

            mutableState.update {
                it.copy(
                    isLoading = false,
                    target = target,
                    cvDocuments = documents,
                    selectedCvId = it.selectedCvId ?: documents.firstOrNull { cv -> cv.isActive }?.id,
                    loadError = null
                )
            }
        }
    }

    fun retry() = load()

    fun onCvSelected(cvId: String) {
        savedState[KEY_CV_ID] = cvId
        mutableState.update { it.copy(selectedCvId = cvId, errors = it.errors - ApplyFieldError.CV_REQUIRED) }
    }

    fun onNoteChange(note: String) {
        savedState[KEY_NOTE] = note
        mutableState.update {
            it.copy(
                note = note,
                errors = if (note.length <= ApplyValidation.NOTE_MAX_LENGTH) {
                    it.errors - ApplyFieldError.NOTE_TOO_LONG
                } else {
                    it.errors
                }
            )
        }
    }

    fun onConsentChange(accepted: Boolean) {
        savedState[KEY_CONSENT] = accepted
        mutableState.update {
            it.copy(
                consentAccepted = accepted,
                errors = if (accepted) it.errors - ApplyFieldError.CONSENT_REQUIRED else it.errors
            )
        }
    }

    fun submit() {
        val current = mutableState.value
        val target = current.target ?: return

        val draft = ApplicationDraft(
            opportunityId = target.opportunityId,
            cvDocumentId = current.selectedCvId,
            note = current.note.trim(),
            consentAccepted = current.consentAccepted
        )

        val errors = ApplyValidation.validate(draft = draft, requiresCv = target.requiresCv)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(errors = errors, submitError = null) }
            return
        }

        mutableState.update { it.copy(isSubmitting = true, submitError = null) }

        viewModelScope.launch {
            when (val result = applicationRepository.submit(draft)) {
                is AppResult.Success -> {
                    // الطلب خلص: المسودة المحفوظة مالهاش لازمة بعد كده.
                    savedState.remove<String>(KEY_NOTE)
                    savedState.remove<String>(KEY_CV_ID)
                    savedState.remove<Boolean>(KEY_CONSENT)
                    mutableState.update { it.copy(isSubmitting = false) }
                    eventChannel.send(ApplyEvent.Submitted(result.value.id))
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSubmitting = false, submitError = result.error)
                }
            }
        }
    }

    private companion object {
        /** مفاتيح المسودة في [SavedStateHandle]. */
        const val KEY_CV_ID = "applyCvId"
        const val KEY_NOTE = "applyNote"
        const val KEY_CONSENT = "applyConsent"
    }
}
