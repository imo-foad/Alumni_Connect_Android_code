package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadCommentDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadReplyDto
import java.util.concurrent.ConcurrentHashMap

/**
 * قراءة صفوف المجتمع من ردود PostgREST.
 *
 * أسماء الحقول من عقد الباك إند (`SocialFeedItem`, `SocialCommentV3`,
 * `SocialCommentReplyV2`, `SocialActor`). الردود القديمة في نفس العقد بتسمّي
 * الكاتب `author_name`، فبنقبل الاسمين.
 */
object SocialFeedRowMapper {

    /** فاصل الكورسور: `created_at|id` — الاتنين بيتبعتوا مع بعض أو ولا حاجة. */
    private const val CURSOR_SEPARATOR = "|"
    private const val ORGANIZATION = "ORGANIZATION"
    private const val DEFAULT_ACTOR_TYPE = "HUMAN"

    fun cursorOf(row: Map<String, Any?>): String? {
        val createdAt = AppRows.text(row, "created_at") ?: return null
        val id = AppRows.text(row, "id") ?: return null
        return createdAt + CURSOR_SEPARATOR + id
    }

    /** (created_at, id) أو null لو الكورسور مش بالشكل المتوقع. */
    fun splitCursor(cursor: String): Pair<String, String>? {
        val at = cursor.indexOf(CURSOR_SEPARATOR)
        if (at <= 0 || at == cursor.length - 1) return null
        return cursor.substring(0, at) to cursor.substring(at + 1)
    }

    private val sessionCache = ConcurrentHashMap<String, String>()

    suspend fun post(
        row: Map<String, Any?>,
        createSignedUrl: suspend (String) -> String? = { null }
    ): CommunityPostDto? {
        val id = AppRows.text(row, "id") ?: return null
        val author = authorOf(row) ?: return null
        val createdAt = AppRows.text(row, "created_at") ?: return null
        val actorType = AppRows.text(row, "actor_type") ?: DEFAULT_ACTOR_TYPE

        val mediaList = AppRows.children(row, "media")
        val storagePath = mediaList.firstOrNull()?.let { AppRows.text(it, "storage_path") }
        val mediaUrl = storagePath?.let { path ->
            sessionCache[path] ?: createSignedUrl(path)?.also { sessionCache[path] = it }
        }

        return CommunityPostDto(
            id = id,
            author = author,
            body = AppRows.text(row, "content").orEmpty(),
            posted_at = createdAt,
            channel_label = channelLabelFor(actorType),
            media_url = mediaUrl,
            like_count = (AppRows.number(row, "likes_count") ?: 0L).toInt(),
            comment_count = (AppRows.number(row, "comments_count") ?: 0L).toInt(),
            liked_by_me = AppRows.flag(row, "liked_by_me") ?: false,
            saved_by_me = AppRows.flag(row, "saved_by_me") ?: false
        )
    }

    fun actor(row: Map<String, Any?>): SocialActorDto? {
        val id = AppRows.text(row, "actor_id") ?: return null
        val name = AppRows.text(row, "display_name") ?: return null
        val actorType = AppRows.text(row, "actor_type") ?: DEFAULT_ACTOR_TYPE
        return SocialActorDto(
            id = id,
            display_name = name,
            subtitle = subtitleFor(actorType),
            initial = AppRows.initial(name),
            actor_type = actorTypeFor(actorType),
            verified = AppRows.flag(row, "organization_verified") ?: false,
            can_publish = AppRows.flag(row, "can_publish") ?: false,
            company_role = AppRows.text(row, "membership_role")
        )
    }

    fun comment(row: Map<String, Any?>): ThreadCommentDto? {
        val id = AppRows.text(row, "id") ?: return null
        val author = authorOf(row) ?: return null
        val createdAt = AppRows.text(row, "created_at") ?: return null
        return ThreadCommentDto(
            id = id,
            author = author,
            body = AppRows.text(row, "content").orEmpty(),
            posted_at = createdAt,
            like_count = 0,
            liked_by_me = false,
            mine = AppRows.flag(row, "mine") ?: false,
            replies = emptyList(),
            reply_count = (AppRows.number(row, "replies_count") ?: 0L).toInt(),
            next_replies_cursor = null
        )
    }

    fun reply(row: Map<String, Any?>): ThreadReplyDto? {
        val id = AppRows.text(row, "id") ?: AppRows.text(row, "comment_id") ?: return null
        val author = authorOf(row) ?: return null
        val createdAt = AppRows.text(row, "created_at") ?: return null
        return ThreadReplyDto(
            id = id,
            author = author,
            body = AppRows.text(row, "content").orEmpty(),
            posted_at = createdAt,
            like_count = 0,
            liked_by_me = false,
            mine = AppRows.flag(row, "mine") ?: false
        )
    }

    private fun authorOf(row: Map<String, Any?>): SocialActorDto? {
        val name = AppRows.text(row, "actor_name")
            ?: AppRows.text(row, "author_name")
            ?: return null
        val actorType = AppRows.text(row, "actor_type") ?: DEFAULT_ACTOR_TYPE
        return SocialActorDto(
            id = AppRows.text(row, "actor_id") ?: AppRows.text(row, "author_id") ?: name,
            display_name = name,
            subtitle = subtitleFor(actorType),
            initial = AppRows.initial(name),
            actor_type = actorTypeFor(actorType),
            verified = AppRows.flag(row, "actor_verified") ?: false,
            can_publish = true,
            company_role = null
        )
    }

    private fun actorTypeFor(actorType: String): String =
        if (actorType.uppercase() == ORGANIZATION) "organization" else "person"

    private fun channelLabelFor(actorType: String): String =
        if (actorType.uppercase() == ORGANIZATION) "منشور جهة" else "منشور مجتمعي"

    private fun subtitleFor(actorType: String): String =
        if (actorType.uppercase() == ORGANIZATION) "جهة على المنصة" else "حساب شخصي"
}
