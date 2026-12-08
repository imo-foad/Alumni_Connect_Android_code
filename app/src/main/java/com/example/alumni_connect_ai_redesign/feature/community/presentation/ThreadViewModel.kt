package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CommentDraftError
import com.example.alumni_connect_ai_redesign.domain.model.ActingAsRules
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.domain.model.ThreadComment
import com.example.alumni_connect_ai_redesign.domain.repository.COMMENT_MAX_LENGTH
import com.example.alumni_connect_ai_redesign.domain.repository.CommentRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** تنبيه قصير بعد أمر ناجح في الخيط. */
/** حدث لمرة واحدة بيتبعت للشاشة عبر قناة، مش عبر الحالة. */
sealed interface ThreadEvent {
    data class Notice(val notice: ThreadNotice) : ThreadEvent
    data class Failure(val error: AppError) : ThreadEvent
    data class Share(val link: String) : ThreadEvent
}

enum class ThreadNotice { REPORT_SENT, COMMENT_DELETED, LINK_COPIED, NOT_BUILT_YET }

/** حالة خيط المنشور (الإطار ٢٦) مع الردود المتفرعة بمستوى واحد. */
data class ThreadUiState(
    val isLoading: Boolean = true,
    val post: CommunityPost? = null,
    val comments: List<ThreadComment> = emptyList(),
    /** إجمالي التعليقات عند السيرفر (بيتحسب معاه الردود زي التصميم). */
    val totalCount: Int = 0,
    val error: AppError? = null,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    /** نص مربع التعليق — نفس المربع بيتحوّل لمربع رد على تعليق. */
    val draft: String = "",
    val draftError: CommentDraftError? = null,
    val isSending: Boolean = false,
    /** التعليق اللي بنرد عليه، أو null لو الكتابة تعليق جديد. */
    val replyingToId: String? = null,
    /** معرّفات التعليقات اللي عليها عملية شغالة — مجموعة مش خانة واحدة. */
    val busyCommentIds: Set<String> = emptySet(),
    /** معرّفات التعليقات اللي بيتحمّل ردودها دلوقتي. */
    val loadingRepliesFor: Set<String> = emptySet(),
    val isPostBusy: Boolean = false,
    val postActionsVisible: Boolean = false,
    val actors: List<SocialActor> = emptyList(),
    /** الهوية اللي بنعلّق/نعمل إعجاب باسمها؛ null = الحساب الشخصي. */
    val actingAsId: String? = null,
    /** إعجاب التعليقات: الوضع الحقيقي بيخفيه لأن السيرفر مش بيدعمه. */
    val canLikeComments: Boolean = true
) {
    val showActingAs: Boolean get() = ActingAsRules.showSwitch(actors)

    val isEmpty: Boolean get() = !isLoading && error == null && comments.isEmpty()

    /**
     * عدد التعليقات اللي لسه ما اتحمّلتش. الإجمالي من السيرفر بيعد الردود
     * كمان، فبنطرح التعليقات المعروضة وردودها.
     */
    val remainingCount: Int
        get() = (totalCount - comments.size - comments.sumOf { it.replies.size }).coerceAtLeast(0)

    /** التعليق اللي الرد موجّه له — بيتعرض في لافتة فوق مربع الكتابة. */
    val replyingTo: ThreadComment?
        get() = comments.firstOrNull { it.id == replyingToId }

    val canSend: Boolean get() = draft.isNotBlank() && !isSending

    /** عدد الحروف المتبقية — التصميم مبيعرضش عدّاد، والقيمة للتحقق بس. */
    val remaining: Int get() = COMMENT_MAX_LENGTH - draft.length
}

/**
 * ViewModel الخيط.
 *
 * التعليقات مرقّمة بالكورسور، والردود مستوى واحد تحت التعليق. كل أمر كتابة
 * بيرجّع الكيان بعد التعديل من المستودع، فالشاشة بتستبدل العنصر بدل ما تعدّل
 * العدّادات محليًا. مربع الكتابة واحد: لو [ThreadUiState.replyingToId] متسجّل
 * بيروح رد على التعليق ده، وإلا بيروح تعليق جديد على المنشور.
 *
 * @param postId معرّف المنشور الجاي من المسار `community/{postId}/thread`.
 */
class ThreadViewModel(
    private val postId: String,
    private val commentRepository: CommentRepository,
    private val communityRepository: CommunityRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        // المسودة بتترجع بعد ما النظام يقتل العملية، مش بتضيع.
        ThreadUiState(draft = savedState.get<String>(DRAFT_KEY).orEmpty())
    )
    val state: StateFlow<ThreadUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<ThreadEvent>(Channel.BUFFERED)
    val events: Flow<ThreadEvent> = eventChannel.receiveAsFlow()

    init {
        mutableState.update { it.copy(canLikeComments = commentRepository.supportsCommentLikes) }
        load()
        viewModelScope.launch {
            val result = communityRepository.loadActors()
            if (result is AppResult.Success) {
                mutableState.update { it.copy(actors = ActingAsRules.options(result.value)) }
            }
        }
    }

    fun onActAs(actorId: String?) {
        if (actorId != null &&
            mutableState.value.actors.none { it.id == actorId && ActingAsRules.canActAs(it) }
        ) return
        mutableState.update { it.copy(actingAsId = actorId) }
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val postResult = commentRepository.loadPost(postId)) {
                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, post = null, error = postResult.error)
                }

                is AppResult.Success -> when (val pageResult = commentRepository.loadComments(postId)) {
                    is AppResult.Success -> mutableState.update {
                        it.copy(
                            isLoading = false,
                            post = postResult.value,
                            comments = pageResult.value.comments,
                            totalCount = pageResult.value.totalCount,
                            nextCursor = pageResult.value.nextCursor,
                            hasMore = pageResult.value.hasMore,
                            error = null
                        )
                    }

                    is AppResult.Failure -> mutableState.update {
                        it.copy(
                            isLoading = false,
                            post = postResult.value,
                            comments = emptyList(),
                            error = pageResult.error
                        )
                    }
                }
            }
        }
    }

    fun retry() = load()

    fun loadMore() {
        val current = mutableState.value
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore || current.isLoading) return

        mutableState.update { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            when (val result = commentRepository.loadComments(postId, cursor = cursor)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoadingMore = false,
                        comments = (it.comments + result.value.comments).distinctBy { c -> c.id },
                        totalCount = result.value.totalCount,
                        nextCursor = result.value.nextCursor,
                        hasMore = result.value.hasMore
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoadingMore = false) }
                    eventChannel.send(ThreadEvent.Failure(result.error))
                }
            }
        }
    }

    fun onDraftChange(value: String) {
        // بنمنع الكتابة فوق الحد بدل ما نظهر خطأ بعد ما المستخدم يخلص.
        if (value.length > COMMENT_MAX_LENGTH) {
            val truncated = value.take(COMMENT_MAX_LENGTH)
            savedState[DRAFT_KEY] = truncated
            mutableState.update {
                it.copy(draft = truncated, draftError = CommentDraftError.TOO_LONG)
            }
            return
        }
        savedState[DRAFT_KEY] = value
        mutableState.update { it.copy(draft = value, draftError = null) }
    }

    /** "رد" تحت تعليق: المربع بيتحوّل لمربع رد على التعليق ده. */
    fun onStartReply(commentId: String) {
        mutableState.update { it.copy(replyingToId = commentId, draftError = null) }
    }

    fun onCancelReply() {
        mutableState.update { it.copy(replyingToId = null, draftError = null) }
    }

    /** إرسال: تعليق جديد لو مفيش تعليق مختار، وإلا رد على المختار. */
    fun onSend() {
        val current = mutableState.value
        if (current.isSending) return

        val body = current.draft.trim()
        if (body.isEmpty()) {
            mutableState.update { it.copy(draftError = CommentDraftError.EMPTY) }
            return
        }
        if (body.length > COMMENT_MAX_LENGTH) {
            mutableState.update { it.copy(draftError = CommentDraftError.TOO_LONG) }
            return
        }

        val parentId = current.replyingToId
        mutableState.update { it.copy(isSending = true, draftError = null) }

        viewModelScope.launch {
            if (parentId == null) {
                when (val result = commentRepository.addComment(postId, body, current.actingAsId)) {
                    is AppResult.Success -> mutableState.update {
                        it.copy(
                            isSending = false,
                            draft = "",
                            comments = it.comments + result.value,
                            totalCount = it.totalCount + 1
                        ).also { savedState[DRAFT_KEY] = "" }
                    }

                    is AppResult.Failure -> {
                        mutableState.update { it.copy(isSending = false) }
                        eventChannel.send(ThreadEvent.Failure(result.error))
                    }
                }
            } else {
                when (val result = commentRepository.addReply(parentId, body, current.actingAsId)) {
                    is AppResult.Success -> mutableState.update { state ->
                        state.copy(
                            isSending = false,
                            draft = "",
                            replyingToId = null,
                            comments = state.comments.map { comment ->
                                if (comment.id == result.value.id) result.value else comment
                            },
                            totalCount = state.totalCount + 1
                        ).also { savedState[DRAFT_KEY] = "" }
                    }

                    is AppResult.Failure -> {
                        mutableState.update { it.copy(isSending = false) }
                        eventChannel.send(ThreadEvent.Failure(result.error))
                    }
                }
            }
        }
    }

    fun onToggleCommentLike(commentId: String) {
        if (commentId in mutableState.value.busyCommentIds) return
        mutableState.update { it.copy(busyCommentIds = it.busyCommentIds + commentId) }

        viewModelScope.launch {
            when (val result = commentRepository.toggleCommentLike(commentId, mutableState.value.actingAsId)) {
                is AppResult.Success -> mutableState.update { state ->
                    state.copy(
                        busyCommentIds = state.busyCommentIds - commentId,
                        comments = state.comments.map { comment ->
                            if (comment.id == result.value.id) result.value else comment
                        }
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(busyCommentIds = it.busyCommentIds - commentId) }
                    eventChannel.send(ThreadEvent.Failure(result.error))
                }
            }
        }
    }

    /** "عرض الردود" تحت تعليق عنده ردود أكتر من الصفحة الأولى. */
    fun onLoadReplies(commentId: String) {
        val current = mutableState.value
        if (commentId in current.loadingRepliesFor) return
        val comment = current.comments.firstOrNull { it.id == commentId } ?: return
        val cursor = comment.nextRepliesCursor ?: return

        mutableState.update { it.copy(loadingRepliesFor = it.loadingRepliesFor + commentId) }

        viewModelScope.launch {
            when (val result = commentRepository.loadReplies(commentId, cursor = cursor)) {
                is AppResult.Success -> mutableState.update { state ->
                    state.copy(
                        loadingRepliesFor = state.loadingRepliesFor - commentId,
                        comments = state.comments.map { item ->
                            if (item.id != commentId) {
                                item
                            } else {
                                item.copy(
                                    replies = (item.replies + result.value.replies).distinctBy { r -> r.id },
                                    nextRepliesCursor = result.value.nextCursor
                                )
                            }
                        }
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(loadingRepliesFor = it.loadingRepliesFor - commentId) }
                    eventChannel.send(ThreadEvent.Failure(result.error))
                }
            }
        }
    }

    fun onReportComment(commentId: String) {
        viewModelScope.launch {
            when (val result = commentRepository.reportComment(commentId, REPORT_REASON)) {
                is AppResult.Success -> eventChannel.send(ThreadEvent.Notice(ThreadNotice.REPORT_SENT))
                is AppResult.Failure -> eventChannel.send(ThreadEvent.Failure(result.error))
            }
        }
    }

    /** "حذف" بيظهر على تعليق المستخدم نفسه بس، والمستودع بيرفض غيره. */
    fun onDeleteComment(commentId: String) {
        val comment = mutableState.value.comments.firstOrNull { it.id == commentId } ?: return

        viewModelScope.launch {
            when (val result = commentRepository.deleteComment(commentId)) {
                is AppResult.Success -> {
                    mutableState.update { state ->
                        state.copy(
                            comments = state.comments.filterNot { it.id == result.value },
                            totalCount = (state.totalCount - 1 - comment.replyCount).coerceAtLeast(0),
                            replyingToId = if (state.replyingToId == result.value) null else state.replyingToId
                        )
                    }
                    eventChannel.send(ThreadEvent.Notice(ThreadNotice.COMMENT_DELETED))
                }

                is AppResult.Failure -> eventChannel.send(ThreadEvent.Failure(result.error))
            }
        }
    }

    fun onTogglePostLike() {
        val post = mutableState.value.post ?: return
        if (mutableState.value.isPostBusy) return
        mutableState.update { it.copy(isPostBusy = true) }

        viewModelScope.launch {
            when (val result = communityRepository.toggleLike(post.id, mutableState.value.actingAsId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isPostBusy = false, post = result.value)
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isPostBusy = false) }
                    eventChannel.send(ThreadEvent.Failure(result.error))
                }
            }
        }
    }

    fun onOpenPostActions() {
        mutableState.update { it.copy(postActionsVisible = true) }
    }

    fun onDismissPostActions() {
        mutableState.update { it.copy(postActionsVisible = false) }
    }

    fun onSharePost() {
        val post = mutableState.value.post ?: return
        mutableState.update { it.copy(postActionsVisible = false) }

        viewModelScope.launch {
            when (val result = communityRepository.sharePost(post.id)) {
                is AppResult.Success -> eventChannel.send(ThreadEvent.Share(result.value))
                is AppResult.Failure -> eventChannel.send(ThreadEvent.Failure(result.error))
            }
        }
    }

    /** بعد ما الرابط اتنسخ فعلاً في الشاشة، بنقول للمستخدم إنه اتنسخ. */
    fun onShareHandled() {
        viewModelScope.launch {
            eventChannel.send(ThreadEvent.Notice(ThreadNotice.LINK_COPIED))
        }
    }

    fun onReportPost() {
        val post = mutableState.value.post ?: return
        mutableState.update { it.copy(postActionsVisible = false) }

        viewModelScope.launch {
            when (val result = communityRepository.reportPost(post.id, REPORT_REASON)) {
                is AppResult.Success -> eventChannel.send(ThreadEvent.Notice(ThreadNotice.REPORT_SENT))
                is AppResult.Failure -> eventChannel.send(ThreadEvent.Failure(result.error))
            }
        }
    }

    /** "حفظ المنشور" مرسوم في التصميم كـ «قريبًا» — مش أمر على المستودع. */
    fun onSaveUnavailable() {
        mutableState.update { it.copy(postActionsVisible = false) }
        viewModelScope.launch {
            eventChannel.send(ThreadEvent.Notice(ThreadNotice.NOT_BUILT_YET))
        }
    }

    /** البحث — الأيقونة مرسومة في الشريط، والشاشة لسه مش موجودة. */
    fun onSearchUnavailable() {
        viewModelScope.launch {
            eventChannel.send(ThreadEvent.Notice(ThreadNotice.NOT_BUILT_YET))
        }
    }

    fun onDraftErrorShown() {
        mutableState.update { it.copy(draftError = null) }
    }

    private companion object {
        /** التصميم مبيحددش سبب للإبلاغ، فبنسجّل تصنيفًا عامًا زي التغذية. */
        const val REPORT_REASON = "inappropriate"

        /** مفتاح مسودة التعليق في [SavedStateHandle]. */
        const val DRAFT_KEY = "threadDraft"
    }
}
