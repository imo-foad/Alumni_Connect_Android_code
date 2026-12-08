package com.example.alumni_connect_ai_redesign.feature.recommendations.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** تنبيه لمرة واحدة بعد "مش مهتم" — الشاشة بتعرضه Toast ومش بتخزنه. */
enum class RecommendationNotice { REMOVED, FAILED }

/** أحداث شاشة التوصيات اللي بتتعرض مرة واحدة. */
sealed interface RecommendationsEvent {
    data class Notice(val notice: RecommendationNotice) : RecommendationsEvent
}

/**
 * حالة شاشة التوصيات (١٩).
 *
 * [nextCursor] و[hasMore] جايين من صفحة المستودع، عشان تحميل المزيد يبقى
 * نفس المسار لما السيرفر يرجّع صفحات.
 */
data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val items: List<RecommendedOpportunity> = emptyList(),
    val filter: RecommendationFilter = RecommendationFilter.ALL,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val error: AppError? = null,
    /** الكارت اللي قسم "ليه الترشيح ده؟" مفتوح عنده (واحد بس). */
    val expandedId: String? = null,
    /** الكارت اللي المستخدم دوس عليه مطوّل وبيسأل نشيله ولا لأ. */
    val pendingDismiss: RecommendedOpportunity? = null
) {
    val picksCount: Int get() = items.size

    val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
}

/**
 * ViewModel التوصيات.
 *
 * تغيير الفلتر بيعيد الطلب للصفحة الأولى بالفلتر الجديد — الفلترة على
 * السيرفر مش في الواجهة.
 */
class RecommendationsViewModel(
    private val recommendationRepository: RecommendationRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(RecommendationsUiState())
    val state: StateFlow<RecommendationsUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<RecommendationsEvent>(Channel.BUFFERED)
    val events: Flow<RecommendationsEvent> = eventChannel.receiveAsFlow()

    /**
     * اللي المستخدم قال عليه "مش مهتم". السيرفر بيقلل ظهوره بنفسه (وزن ‎-2.0)،
     * بس الكاش المحلي بيرجّعه مع تبديل الفلتر، فبنستثنيه هنا كمان.
     */
    private val dismissedIds = mutableSetOf<String>()

    init {
        load()
    }

    fun load() {
        val filter = mutableState.value.filter
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (
                val result = recommendationRepository.loadRecommendations(
                    filter = filter,
                    page = PageRequest.First
                )
            ) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        items = result.value.items.filterNot { pick -> pick.id in dismissedIds },
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor,
                        error = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, items = emptyList(), error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onToggleExplanation(id: String) {
        mutableState.update { it.copy(expandedId = if (it.expandedId == id) null else id) }
    }

    /**
     * المستخدم فتح كارت توصية: بنسجّل VIEW (وزن +0.2 لكل مجال) وبعدها الشاشة
     * بتنقّل. الفشل مش بيوقف الفتح، فمفيش حالة خطأ هنا.
     */
    fun onRecommendationOpened(item: RecommendedOpportunity) {
        viewModelScope.launch {
            recommendationRepository.recordInteraction(item.id, RecommendationInteraction.VIEW)
        }
    }

    /** دوس مطوّل على كارت: بنسأل الأول قبل ما نشيله. */
    fun onRecommendationLongPressed(item: RecommendedOpportunity) {
        mutableState.update { it.copy(pendingDismiss = item) }
    }

    fun onDismissCancelled() {
        mutableState.update { it.copy(pendingDismiss = null) }
    }

    /**
     * "مش مهتم" مؤكّد: الكارت بيختفي فورًا وإشارة NOT_INTERESTED (وزن ‎-2.0)
     * بتتبعت. لو التسجيل فشل، الكارت بيرجع مكانه وقناة الأحداث بتقول للمستخدم
     * إن الحفظ مش تم — القايمة مش بتكدب عليه.
     */
    fun onNotInterestedConfirmed() {
        val item = mutableState.value.pendingDismiss ?: return
        val index = mutableState.value.items.indexOfFirst { pick -> pick.id == item.id }

        mutableState.update {
            it.copy(
                pendingDismiss = null,
                items = it.items.filterNot { pick -> pick.id == item.id }
            )
        }

        viewModelScope.launch {
            val result = recommendationRepository.recordInteraction(
                item.id,
                RecommendationInteraction.NOT_INTERESTED
            )
            if (result is AppResult.Success) {
                dismissedIds += item.id
                eventChannel.send(RecommendationsEvent.Notice(RecommendationNotice.REMOVED))
            } else {
                mutableState.update { current ->
                    if (current.items.any { pick -> pick.id == item.id }) {
                        current
                    } else {
                        current.copy(
                            items = current.items.toMutableList().apply {
                                add(index.coerceIn(0, size), item)
                            }
                        )
                    }
                }
                eventChannel.send(RecommendationsEvent.Notice(RecommendationNotice.FAILED))
            }
        }
    }

    fun onFilterSelected(filter: RecommendationFilter) {
        if (filter == mutableState.value.filter) return
        mutableState.update { it.copy(filter = filter, expandedId = null) }
        load()
    }
}
