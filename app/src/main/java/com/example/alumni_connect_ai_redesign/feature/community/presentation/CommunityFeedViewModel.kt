package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.AchievementHighlight
import com.example.alumni_connect_ai_redesign.domain.model.ActingAsRules
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.FeedOpportunityCard
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.domain.model.MemberSuggestion
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** تنبيه قصير بعد أمر ناجح (إبلاغ، مشاركة، عنصر لسه مش مبني). */
/** حدث لمرة واحدة بيتبعت للشاشة عبر قناة، مش عبر الحالة. */
sealed interface CommunityFeedEvent {
    data class Notice(val notice: CommunityNotice) : CommunityFeedEvent
    data class Failure(val error: AppError) : CommunityFeedEvent
    data class Share(val link: String) : CommunityFeedEvent
}

enum class CommunityNotice { REPORT_SENT, LINK_COPIED, NOT_BUILT_YET, SAVED }

/** حالة تغذية المجتمع (الإطار ٢٣ + لوحة خيارات المنشور ٢٤). */
data class CommunityFeedUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val posts: List<CommunityPost> = emptyList(),
    val highlight: AchievementHighlight? = null,
    val suggestion: MemberSuggestion? = null,
    val error: AppError? = null,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    /** المنشور اللي لوحة خياراته مفتوحة، أو null. */
    val actionsPostId: String? = null,
    /** المنشور اللي عليه أمر شغّال (إعجاب) — بيقفل زراره. */
    val busyPostId: String? = null,
    val isCongratulating: Boolean = false,
    /** بطاقة الفرصة المنشورة (أول صفحة بس). */
    val opportunity: FeedOpportunityCard? = null,
    /** خيارات "النشر باسم" المسموحة (الحساب الشخصي + الجهات المسموحة). */
    val actors: List<SocialActor> = emptyList(),
    /** معرّف الجهة المختارة؛ null = الحساب الشخصي. */
    val actingAsId: String? = null
) {
    val showActingAs: Boolean get() = ActingAsRules.showSwitch(actors)

    val isEmpty: Boolean get() = !isLoading && error == null && posts.isEmpty()

    /** المنشور المفتوح عليه لوحة الخيارات. */
    val actionsPost: CommunityPost?
        get() = posts.firstOrNull { it.id == actionsPostId }
}

/**
 * ViewModel التغذية.
 *
 * التغذية مرقّمة: [loadMore] بيجيب الصفحة اللي بعدها بالكورسور، و[refresh]
 * بيعيد أول صفحة (بيتنادى بعد نشر منشور جديد). الإعجاب والتهنئة أوامر بترجّع
 * الكيان بعد التعديل، فبنستبدله في القائمة بدل ما نعدّل العدّاد محليًا.
 */
class CommunityFeedViewModel(
    private val communityRepository: CommunityRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(CommunityFeedUiState())
    val state: StateFlow<CommunityFeedUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<CommunityFeedEvent>(Channel.BUFFERED)
    val events: Flow<CommunityFeedEvent> = eventChannel.receiveAsFlow()

    init {
        load()
        loadActors()
    }

    /** الهويات المسموحة من `get_my_social_actors`؛ فشلها ما بيوقفش التغذية. */
    private fun loadActors() {
        viewModelScope.launch {
            val result = communityRepository.loadActors()
            if (result is AppResult.Success) {
                mutableState.update { it.copy(actors = ActingAsRules.options(result.value)) }
            }
        }
    }

    fun onActAs(actorId: String?) {
        val state = mutableState.value
        if (actorId != null && state.actors.none { it.id == actorId && ActingAsRules.canActAs(it) }) return
        mutableState.update { it.copy(actingAsId = actorId) }
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = communityRepository.loadFeed()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        posts = result.value.posts,
                        highlight = result.value.highlight,
                        suggestion = result.value.suggestion,
                        opportunity = result.value.opportunity,
                        nextCursor = result.value.nextCursor,
                        hasMore = result.value.hasMore,
                        error = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, posts = emptyList(), error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    /** إعادة تحميل أول صفحة من غير ما نمسح المحتوى المعروض. */
    fun refresh() {
        if (mutableState.value.isRefreshing) return
        mutableState.update { it.copy(isRefreshing = true) }

        viewModelScope.launch {
            when (val result = communityRepository.loadFeed()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isRefreshing = false,
                        posts = result.value.posts,
                        highlight = result.value.highlight,
                        suggestion = result.value.suggestion,
                        nextCursor = result.value.nextCursor,
                        hasMore = result.value.hasMore,
                        error = null
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isRefreshing = false) }
                    eventChannel.send(CommunityFeedEvent.Failure(result.error))
                }
            }
        }
    }

    fun loadMore() {
        val current = mutableState.value
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore || current.isLoading) return

        mutableState.update { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            when (val result = communityRepository.loadFeed(cursor = cursor)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoadingMore = false,
                        posts = (it.posts + result.value.posts).distinctBy { p -> p.id },
                        nextCursor = result.value.nextCursor,
                        hasMore = result.value.hasMore
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoadingMore = false) }
                    eventChannel.send(CommunityFeedEvent.Failure(result.error))
                }
            }
        }
    }

    fun onToggleLike(postId: String) {
        if (mutableState.value.busyPostId != null) return
        mutableState.update { it.copy(busyPostId = postId) }

        viewModelScope.launch {
            when (val result = communityRepository.toggleLike(postId, mutableState.value.actingAsId)) {
                is AppResult.Success -> mutableState.update { state ->
                    state.copy(
                        busyPostId = null,
                        posts = state.posts.map { post ->
                            if (post.id == result.value.id) result.value else post
                        }
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(busyPostId = null) }
                    eventChannel.send(CommunityFeedEvent.Failure(result.error))
                }
            }
        }
    }

    fun onCongratulate() {
        val highlight = mutableState.value.highlight ?: return
        if (mutableState.value.isCongratulating) return
        mutableState.update { it.copy(isCongratulating = true) }

        viewModelScope.launch {
            when (val result = communityRepository.congratulate(highlight.id)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isCongratulating = false, highlight = result.value)
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isCongratulating = false) }
                    eventChannel.send(CommunityFeedEvent.Failure(result.error))
                }
            }
        }
    }

    fun onOpenActions(postId: String) {
        mutableState.update { it.copy(actionsPostId = postId) }
    }

    fun onDismissActions() {
        mutableState.update { it.copy(actionsPostId = null) }
    }

    fun onShare(postId: String) {
        mutableState.update { it.copy(actionsPostId = null) }

        viewModelScope.launch {
            when (val result = communityRepository.sharePost(postId)) {
                is AppResult.Success -> eventChannel.send(CommunityFeedEvent.Share(result.value))
                is AppResult.Failure -> eventChannel.send(CommunityFeedEvent.Failure(result.error))
            }
        }
    }

    /** الشاشة نسخت الرابط — بنصفّره وبنسجّل التنبيه. */
    fun onShareHandled() {
        viewModelScope.launch {
            eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.LINK_COPIED))
        }
    }

    fun onReport(postId: String) {
        mutableState.update { it.copy(actionsPostId = null) }

        viewModelScope.launch {
            when (val result = communityRepository.reportPost(postId, REPORT_REASON)) {
                is AppResult.Success -> eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.REPORT_SENT))
                is AppResult.Failure -> eventChannel.send(CommunityFeedEvent.Failure(result.error))
            }
        }
    }

    /** "حفظ المنشور" مرسوم في التصميم كـ «قريبًا» — مش أمر على المستودع. */
    fun onSaveUnavailable() {
        viewModelScope.launch {
            eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.NOT_BUILT_YET))
        }
    }

    /** حفظ المنشور — أمر حقيقي على ٠٠٤٦، مش «قريبًا» زي الأول. */
    fun onToggleSave(postId: String) {
        if (mutableState.value.busyPostId != null) return
        mutableState.update { it.copy(busyPostId = postId) }

        viewModelScope.launch {
            when (val result = communityRepository.toggleSave(postId)) {
                is AppResult.Success -> {
                    mutableState.update { state ->
                        state.copy(
                            busyPostId = null,
                            posts = state.posts.map { post ->
                                if (post.id == result.value.id) result.value else post
                            }
                        )
                    }
                    eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.SAVED))
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(busyPostId = null) }
                    eventChannel.send(CommunityFeedEvent.Failure(result.error))
                }
            }
        }
    }

    /** "تعرّف عليهم" في اقتراح التواصل — مفيش شاشة ليه في المستند. */
    fun onDiscoverMembers() {
        viewModelScope.launch {
            eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.NOT_BUILT_YET))
        }
    }

    /** البحث — الأيقونة مرسومة، والشاشة لسه مش موجودة. */
    fun onSearchUnavailable() {
        viewModelScope.launch {
            eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.NOT_BUILT_YET))
        }
    }

    private companion object {
        /** التصميم مبيحددش سبب للإبلاغ، فبنسجّل تصنيفًا عامًا. */
        const val REPORT_REASON = "inappropriate"
    }
}
