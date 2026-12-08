package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadCommentDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadRepliesPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadReplyDto
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.ThreadComment
import com.example.alumni_connect_ai_redesign.domain.model.ThreadPage
import com.example.alumni_connect_ai_redesign.domain.model.ThreadRepliesPage
import com.example.alumni_connect_ai_redesign.domain.model.ThreadReply

/** التحويل من شكل الشبكة لنماذج الخيط. */
object CommentMapper {

    fun toDomain(dto: ThreadReplyDto): ThreadReply = ThreadReply(
        id = dto.id,
        author = CommunityMapper.toDomain(dto.author),
        body = dto.body,
        postedAt = AppInstant(Iso8601.parseMillis(dto.posted_at)),
        likeCount = dto.like_count,
        likedByMe = dto.liked_by_me,
        isMine = dto.mine
    )

    fun toDomain(dto: ThreadCommentDto): ThreadComment = ThreadComment(
        id = dto.id,
        author = CommunityMapper.toDomain(dto.author),
        body = dto.body,
        postedAt = AppInstant(Iso8601.parseMillis(dto.posted_at)),
        likeCount = dto.like_count,
        likedByMe = dto.liked_by_me,
        isMine = dto.mine,
        replies = dto.replies.map { toDomain(it) },
        replyCount = dto.reply_count,
        nextRepliesCursor = dto.next_replies_cursor
    )

    fun toDomain(dto: ThreadPageDto): ThreadPage = ThreadPage(
        comments = dto.comments.map { toDomain(it) },
        totalCount = dto.total_count,
        nextCursor = dto.next_cursor,
        hasMore = dto.has_more
    )

    fun toDomain(dto: ThreadRepliesPageDto): ThreadRepliesPage = ThreadRepliesPage(
        replies = dto.replies.map { toDomain(it) },
        nextCursor = dto.next_cursor,
        hasMore = dto.has_more
    )
}
