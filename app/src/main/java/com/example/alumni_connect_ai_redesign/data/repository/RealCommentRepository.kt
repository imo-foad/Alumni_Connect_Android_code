package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CommentMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CommunityMapper
import com.example.alumni_connect_ai_redesign.data.mapper.SocialFeedRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.SocialPostCache
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadCommentDto
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.domain.model.ThreadComment
import com.example.alumni_connect_ai_redesign.domain.model.ThreadPage
import com.example.alumni_connect_ai_redesign.domain.model.ThreadRepliesPage
import com.example.alumni_connect_ai_redesign.domain.repository.CommentRepository

/**
 * خيط المنشور (٢٦ و٢٧) من RPCs الباك إند.
 *
 * - المنشور نفسه بيتقرأ من [posts] (كاش التغذية)، لأن العقد مالوش RPC لمنشور
 *   واحد. لو الكاش ضاع (العملية اتقتلت) بنجيب صفحة واحدة من التغذية وندوّر
 *   على المعرّف فيها قبل ما نعلن إنه مش موجود.
 * - التعليقات: `get_social_post_comments_v3` (مستوى واحد + replies_count).
 * - الردود: `get_social_comment_replies_v2` / `reply_to_social_comment_v2`.
 * - الإعجاب على التعليقات مش موجود في العقد خالص، فـ [supportsCommentLikes]
 *   بترجّع false والشاشة بتخفي الزرار في الوضع الحقيقي.
 */
class RealCommentRepository(
    private val gateway: BackendGateway,
    private val posts: SocialPostCache,
    private val actors: () -> List<SocialActor> = { emptyList() }
) : CommentRepository {

    override val supportsCommentLikes: Boolean get() = false

    /** آخر تعليقات محمّلة — الرد بيتبني عليها عشان يرجع الأب كامل. */
    private val comments = LinkedHashMap<String, ThreadCommentDto>()

    override suspend fun loadPost(postId: String): AppResult<CommunityPost> {
        posts.get(postId)?.let { return AppResult.Success(it) }
        val rows = when (val result = fetchRows(FEED_RPC, mapOf("p_limit" to FEED_FALLBACK_LIMIT))) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull { AppRows.text(it, "id") == postId } ?: return notFound()
        val dto = SocialFeedRowMapper.post(row) { path ->
            when (val result = gateway.signedUrl("social-media", path, 3600)) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> null
            }
        } ?: return AppResult.Failure(AppError.MalformedResponse)
        val post = CommunityMapper.toDomain(dto)
        posts.update(post)
        return AppResult.Success(post)
    }

    override suspend fun loadComments(
        postId: String,
        cursor: String?,
        pageSize: Int
    ): AppResult<ThreadPage> {
        val limit = pageSize.coerceIn(1, MAX_LIMIT)
        val body = linkedMapOf<String, Any?>("p_post_id" to postId, "p_limit" to limit)
        addCursor(body, cursor)?.let { return it }
        val rows = when (val result = fetchRows(COMMENTS_RPC, body)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val loaded = rows.mapNotNull { SocialFeedRowMapper.comment(it) }
        loaded.forEach { comments[it.id] = it }
        val nextCursor = nextCursorOf(rows, limit)
        return AppResult.Success(
            ThreadPage(
                comments = loaded.map { CommentMapper.toDomain(it) },
                totalCount = posts.get(postId)?.commentCount ?: loaded.size,
                nextCursor = nextCursor,
                hasMore = nextCursor != null
            )
        )
    }

    override suspend fun loadReplies(
        commentId: String,
        cursor: String?,
        pageSize: Int
    ): AppResult<ThreadRepliesPage> {
        val limit = pageSize.coerceIn(1, MAX_LIMIT)
        val body = linkedMapOf<String, Any?>("p_parent_comment_id" to commentId, "p_limit" to limit)
        addCursor(body, cursor)?.let { return it }
        val rows = when (val result = fetchRows(REPLIES_RPC, body)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val replies = rows.mapNotNull { SocialFeedRowMapper.reply(it) }
        val nextCursor = nextCursorOf(rows, limit)
        return AppResult.Success(
            ThreadRepliesPage(
                replies = replies.map { CommentMapper.toDomain(it) },
                nextCursor = nextCursor,
                hasMore = nextCursor != null
            )
        )
    }

    override suspend fun addComment(
        postId: String,
        body: String,
        actorId: String?
    ): AppResult<ThreadComment> {
        val actor = actorFor(actorId) ?: return actorMissing()
        val payload = linkedMapOf<String, Any?>(
            "p_post_id" to postId,
            "p_actor_id" to actor.id,
            "p_content" to body
        )
        val row = when (val result = gateway.rpcRow(ADD_COMMENT_RPC, payload)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val id = AppRows.text(row, "comment_id") ?: AppRows.text(row, "id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val createdAt = AppRows.text(row, "created_at")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val dto = ThreadCommentDto(
            id = id,
            author = actorDto(actor),
            body = AppRows.text(row, "content") ?: body,
            posted_at = createdAt,
            like_count = 0,
            liked_by_me = false,
            mine = true,
            replies = emptyList(),
            reply_count = 0,
            next_replies_cursor = null
        )
        comments[id] = dto
        return AppResult.Success(CommentMapper.toDomain(dto))
    }

    override suspend fun addReply(
        commentId: String,
        body: String,
        actorId: String?
    ): AppResult<ThreadComment> {
        val parent = comments[commentId] ?: return notFound()
        val actor = actorFor(actorId) ?: return actorMissing()
        val payload = linkedMapOf<String, Any?>(
            "p_comment_id" to commentId,
            "p_actor_id" to actor.id,
            "p_content" to body
        )
        val row = when (val result = gateway.rpcRow(REPLY_RPC, payload)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val reply = SocialFeedRowMapper.reply(row)
            ?: return AppResult.Failure(AppError.MalformedResponse)
        // الشاشة بتستبدل التعليق الأب باللي بيرجع، فلازم يرجع بالردود القديمة + الجديد.
        val updated = parent.copy(
            replies = parent.replies + reply,
            reply_count = parent.reply_count + 1
        )
        comments[commentId] = updated
        return AppResult.Success(CommentMapper.toDomain(updated))
    }

    /** مفيش RPC لإعجاب التعليقات في العقد؛ الشاشة بتخفي الزرار في الوضع الحقيقي. */
    override suspend fun toggleCommentLike(
        commentId: String,
        actorId: String?
    ): AppResult<ThreadComment> = AppResult.Failure(
        AppError.Validation(COMMENT_LIKES_UNAVAILABLE_CODE)
    )

    override suspend fun reportComment(commentId: String, reason: String): AppResult<ThreadComment> {
        val comment = comments[commentId] ?: return notFound()
        val payload = linkedMapOf<String, Any?>(
            "p_target_type" to "COMMENT",
            "p_target_id" to commentId,
            "p_category" to categoryOf(reason)
        )
        return when (val result = gateway.rpcJson(REPORT_RPC, payload)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(CommentMapper.toDomain(comment))
        }
    }

    override suspend fun deleteComment(commentId: String): AppResult<String> {
        val payload = linkedMapOf<String, Any?>("p_comment_id" to commentId)
        return when (val result = gateway.rpcJson(DELETE_COMMENT_RPC, payload)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                comments.remove(commentId)
                AppResult.Success(commentId)
            }
        }
    }

    private suspend fun fetchRows(
        name: String,
        body: Map<String, Any?>
    ): AppResult<List<Map<String, Any?>>> {
        val json = when (val result = gateway.rpcJson(name, body)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val rows = AppRows.rows(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(rows)
    }

    /** الكورسور بيتبعت بحقليه مع بعض أو مش بيتبعت خالص. */
    private fun addCursor(body: MutableMap<String, Any?>, cursor: String?): AppResult.Failure? {
        if (cursor == null) return null
        val keys = SocialFeedRowMapper.splitCursor(cursor)
            ?: return AppResult.Failure(AppError.MalformedResponse)
        body["p_before_created_at"] = keys.first
        body["p_before_id"] = keys.second
        return null
    }

    private fun nextCursorOf(rows: List<Map<String, Any?>>, limit: Int): String? =
        if (rows.size >= limit) rows.lastOrNull()?.let { SocialFeedRowMapper.cursorOf(it) } else null

    /** الهوية المطلوبة، أو الحساب الشخصي لما الشاشة تبعت null. */
    private fun actorFor(actorId: String?): SocialActor? {
        val all = actors()
        if (actorId != null) return all.firstOrNull { it.id == actorId }
        return all.firstOrNull { !it.isOrganization }
    }

    private fun actorDto(actor: SocialActor): SocialActorDto = SocialActorDto(
        id = actor.id,
        display_name = actor.displayName,
        subtitle = actor.subtitle,
        initial = actor.initial,
        actor_type = if (actor.isOrganization) "organization" else "person",
        verified = actor.isVerified,
        can_publish = actor.canPublish,
        company_role = actor.companyRole?.name
    )

    private fun notFound(): AppResult.Failure =
        AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))

    private fun actorMissing(): AppResult.Failure =
        AppResult.Failure(AppError.Validation(ACTOR_MISSING_CODE))

    private fun categoryOf(reason: String): String {
        val code = reason.trim().uppercase()
        return if (code in REPORT_CATEGORIES) code else "OTHER"
    }

    private companion object {
        const val FEED_RPC = "get_social_feed_v3"
        const val COMMENTS_RPC = "get_social_post_comments_v3"
        const val REPLIES_RPC = "get_social_comment_replies_v2"
        const val ADD_COMMENT_RPC = "add_social_comment_v2"
        const val REPLY_RPC = "reply_to_social_comment_v2"
        const val DELETE_COMMENT_RPC = "delete_social_comment"
        const val REPORT_RPC = "create_social_content_report"
        const val MAX_LIMIT = 50
        const val FEED_FALLBACK_LIMIT = 50
        const val POST_NOT_FOUND_CODE = "SOCIAL_POST_NOT_FOUND"
        const val ACTOR_MISSING_CODE = "SOCIAL_ACTOR_NOT_FOUND"
        const val COMMENT_LIKES_UNAVAILABLE_CODE = "SOCIAL_COMMENT_LIKES_UNAVAILABLE"

        val REPORT_CATEGORIES = setOf(
            "SPAM",
            "HARASSMENT",
            "HATE_OR_VIOLENCE",
            "THREATS",
            "SCAM",
            "PRIVACY",
            "INAPPROPRIATE",
            "OTHER"
        )
    }
}
