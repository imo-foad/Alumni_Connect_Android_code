package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository
import com.example.alumni_connect_ai_redesign.domain.validation.CvFieldError
import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة محرّر اقتراح واحد (جولة ٣٤). [title] هو المسمى الوظيفي للخبرة واسم الشهادة/الكورس. */
data class CvEditorState(
    val suggestionId: String,
    val type: CvSuggestionType,
    val level: SkillLevel,
    val title: String = "",
    val company: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val isCurrent: Boolean = false,
    val issuer: String = "",
    val issueDate: String = "",
    val errors: Set<CvFieldError> = emptySet(),
    val isSaving: Boolean = false
)

/** حالة شاشة اقتراحات السيرة (٢٢). */
data class CvSuggestionsUiState(
    val isLoading: Boolean = true,
    val set: CvSuggestionSet? = null,
    val selectedType: CvSuggestionType = CvSuggestionType.SKILL,
    val error: AppError? = null,
    val isDeciding: Boolean = false,
    val isConfirming: Boolean = false,
    val actionError: AppError? = null,
    /** عدد العناصر المقبولة بعد تأكيد ناجح — الشاشة بتقفل عليه. */
    val confirmedCount: Int? = null,
    /** المحرّر المفتوح حاليًا، ولا null. */
    val editor: CvEditorState? = null
) {
    val visible get() = set?.ofType(selectedType).orEmpty()

    val pendingCount: Int get() = set?.pendingCount ?: 0

    val isEmpty: Boolean get() = !isLoading && error == null && visible.isEmpty()
}

/**
 * ViewModel اقتراحات السيرة.
 *
 * كل قرار (قبول/رفض) أمر بيرجّع المجموعة بعد التحديث، والتأكيد أمر بيرجّع عدد
 * المقبول. الشاشة بتقرأ من الرد، مش بتعدّل الحالة بنفسها.
 */
class CvSuggestionsViewModel(
    private val cvRepository: CvRepository,
    private val cvId: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(CvSuggestionsUiState())
    val state: StateFlow<CvSuggestionsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = cvRepository.loadSuggestions(cvId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, set = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, set = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onTypeSelected(type: CvSuggestionType) {
        mutableState.update { it.copy(selectedType = type) }
    }

    fun onDecide(suggestionId: String, decision: CvSuggestionDecision) {
        if (mutableState.value.isDeciding) return
        // عنصر ناقص بيانات بيشترطها السيرفر؟ القبول بيفتح المحرّر لاستكمالها.
        if (decision == CvSuggestionDecision.ACCEPTED) {
            val suggestion = mutableState.value.set?.suggestions?.firstOrNull { it.id == suggestionId }
            if (suggestion?.needsReview == true) {
                onEditRequested(suggestionId)
                return
            }
        }
        mutableState.update { it.copy(isDeciding = true, actionError = null) }

        viewModelScope.launch {
            when (
                val result = cvRepository.decideSuggestion(
                    cvId = cvId,
                    suggestionId = suggestionId,
                    decision = decision
                )
            ) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isDeciding = false, set = result.value, actionError = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isDeciding = false, actionError = result.error)
                }
            }
        }
    }

    /** فتح المحرّر لاقتراح، مهيأ بالقيم الحالية (المستوى الافتراضي مبتدئ زي السيرفر). */
    fun onEditRequested(suggestionId: String) {
        val suggestion = mutableState.value.set?.suggestions?.firstOrNull { it.id == suggestionId } ?: return
        mutableState.update {
            it.copy(
                editor = CvEditorState(
                    suggestionId = suggestion.id,
                    type = suggestion.type,
                    level = suggestion.fields.level ?: SkillLevel.BEGINNER,
                    title = suggestion.fields.title.orEmpty(),
                    company = suggestion.fields.company.orEmpty(),
                    startDate = suggestion.fields.startDate.orEmpty(),
                    endDate = suggestion.fields.endDate.orEmpty(),
                    isCurrent = suggestion.fields.isCurrent,
                    issuer = suggestion.fields.issuer.orEmpty(),
                    issueDate = suggestion.fields.issueDate.orEmpty()
                )
            )
        }
    }

    /** تعديل أي حقل في المحرّر — بيمسح أخطاء التحقق الظاهرة. */
    fun onEditorChange(next: CvEditorState) {
        mutableState.update { it.copy(editor = next.copy(errors = emptySet())) }
    }

    fun onEditorDismiss() {
        if (mutableState.value.editor?.isSaving == true) return
        mutableState.update { it.copy(editor = null) }
    }

    /** حفظ التعديل — مش قبول: القرار بيفضل معلّق. التحقق هنا بنفس قواعد السيرفر. */
    fun onEditorSave() {
        val editor = mutableState.value.editor ?: return
        if (editor.isSaving) return
        val fields = CvSuggestionValidator.normalize(
            CvSuggestionFields(
                level = editor.level,
                title = editor.title,
                company = editor.company,
                startDate = editor.startDate,
                endDate = editor.endDate,
                isCurrent = editor.isCurrent,
                issuer = editor.issuer,
                issueDate = editor.issueDate
            )
        )
        val errors = CvSuggestionValidator.validate(editor.type, fields)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(editor = editor.copy(errors = errors)) }
            return
        }
        mutableState.update { it.copy(editor = editor.copy(isSaving = true, errors = emptySet()), actionError = null) }

        viewModelScope.launch {
            when (
                val result = cvRepository.editSuggestion(
                    cvId = cvId,
                    suggestionId = editor.suggestionId,
                    fields = fields
                )
            ) {
                is AppResult.Success -> mutableState.update {
                    it.copy(set = result.value, editor = null, actionError = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(editor = it.editor?.copy(isSaving = false), actionError = result.error)
                }
            }
        }
    }

    fun onConfirm() {
        if (mutableState.value.isConfirming) return
        mutableState.update { it.copy(isConfirming = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.confirmReview(cvId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isConfirming = false, confirmedCount = result.value)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isConfirming = false, actionError = result.error)
                }
            }
        }
    }
}
