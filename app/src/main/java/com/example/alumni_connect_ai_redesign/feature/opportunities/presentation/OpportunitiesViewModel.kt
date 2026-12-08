package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository
import com.example.alumni_connect_ai_redesign.feature.opportunities.domain.OpportunityFormat
import com.example.alumni_connect_ai_redesign.feature.opportunities.domain.OpportunitySort
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة شاشة قائمة الفرص (الإطار ١٠).
 *
 * [all] هي القائمة المحمّلة من المستودع، و[visible] هي نتيجة البحث والنوع
 * والفلاتر والترتيب. [visible] بتتحسب في الـ ViewModel مرة واحدة عند كل تغيير
 * وتتخزن في الحالة، فالشاشة بتقرأها زي أي حقل تاني بدل ما تعيد الحساب في كل
 * إعادة رسم.
 */
data class OpportunitiesUiState(
    val isLoading: Boolean = true,
    val all: List<Opportunity> = emptyList(),
    val query: String = "",
    val kind: OpportunityKind = OpportunityKind.JOB,
    val savedOnly: Boolean = false,
    val openOnly: Boolean = false,
    val cvOnly: Boolean = false,
    val showFilters: Boolean = false,
    val sort: OpportunitySort = OpportunitySort.NEWEST,
    val error: AppError? = null,
    val saveError: AppError? = null,
    /** القائمة بعد الفلترة والترتيب — متحسوبة هنا، مش خاصية محسوبة. */
    val visible: List<Opportunity> = emptyList(),
    /** عدد الفرص المفتوحة في [visible] — محسوب معاها. */
    val openCount: Int = 0
) {
    val isEmpty: Boolean
        get() = !isLoading && error == null && visible.isEmpty()
}

/**
 * ViewModel قائمة الفرص.
 *
 * التحميل مرة واحدة، والبحث/النوع/الفلاتر/الترتيب كلهم حالة محلية بتعيد
 * حساب [OpportunitiesUiState.visible]. الحفظ (أيقونة الكتاب) بيمرّ على
 * المستودع عشان يفضل هو مصدر الحقيقة، والقائمة بتتحدّث بنتيجة المستودع.
 */
class OpportunitiesViewModel(
    private val opportunityRepository: OpportunityRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(OpportunitiesUiState())
    val state: StateFlow<OpportunitiesUiState> = mutableState.asStateFlow()

    /** مهمة تأخير البحث — كل حرف بيلغي اللي قبله. */
    private var queryJob: Job? = null

    init {
        load()
    }

    /**
     * بيحسب [OpportunitiesUiState.visible] و[OpportunitiesUiState.openCount]
     * مرة واحدة ويعيدهم في الحالة. الحساب O(n log n) فبيحصل عند تغيير مدخلات
     * واحد، مش في كل قراءة للشاشة.
     */
    private fun OpportunitiesUiState.withVisible(): OpportunitiesUiState {
        val list = OpportunityFormat.visible(
            all = all,
            query = query,
            kind = kind,
            savedOnly = savedOnly,
            openOnly = openOnly,
            cvOnly = cvOnly,
            sort = sort
        )
        return copy(
            visible = list,
            openCount = OpportunityFormat.openCount(list)
        )
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = opportunityRepository.loadOpportunities()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, all = result.value, error = null).withVisible()
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    /**
     * البحث متأخر ٢٥٠ مللي: كل حرف بيحدّث النص فوراً (عشان الحقل يفضل متجاوب)
     * لكن الفلترة والترتيب بيحصلوا مرة واحدة بعد ما الكتابة تهدى.
     */
    fun onQueryChange(query: String) {
        mutableState.update { it.copy(query = query) }
        queryJob?.cancel()
        queryJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            mutableState.update { it.withVisible() }
        }
    }

    fun onKindChange(kind: OpportunityKind) {
        mutableState.update { it.copy(kind = kind).withVisible() }
    }

    fun toggleSavedOnly() {
        mutableState.update { it.copy(savedOnly = !it.savedOnly).withVisible() }
    }

    fun toggleFilters() {
        mutableState.update { it.copy(showFilters = !it.showFilters) }
    }

    fun toggleOpenOnly() {
        mutableState.update { it.copy(openOnly = !it.openOnly).withVisible() }
    }

    fun toggleCvOnly() {
        mutableState.update { it.copy(cvOnly = !it.cvOnly).withVisible() }
    }

    /** تبديل الترتيب بين الأحدث والأقرب موعداً (زر "الأحدث" في المستند). */
    fun toggleSort() {
        mutableState.update {
            it.copy(
                sort = if (it.sort == OpportunitySort.NEWEST) {
                    OpportunitySort.DEADLINE
                } else {
                    OpportunitySort.NEWEST
                }
            ).withVisible()
        }
    }

    /** حفظ/إلغاء حفظ فرصة — القائمة بتتحدّث بنتيجة المستودع. */
    fun toggleSaved(id: String) {
        mutableState.update { it.copy(saveError = null) }

        viewModelScope.launch {
            when (val result = opportunityRepository.toggleSaved(id)) {
                is AppResult.Success -> mutableState.update { current ->
                    current.copy(
                        all = current.all.map { if (it.id == id) result.value else it }
                    ).withVisible()
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(saveError = result.error)
                }
            }
        }
    }

    private companion object {
        /** مدة تأخير البحث بعد آخر حرف. */
        const val SEARCH_DEBOUNCE_MILLIS = 250L
    }
}
