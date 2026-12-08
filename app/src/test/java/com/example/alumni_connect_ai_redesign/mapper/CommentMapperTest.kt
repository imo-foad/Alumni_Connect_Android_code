package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.CommentMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadCommentDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadRepliesPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ThreadReplyDto
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحويل خيط التعليقات: الردود المتداخلة و"تعليقي أنا" والترقيم. */
class CommentMapperTest {

    private val feature = "CommentMapper"

    @Test
    fun commentCarriesItsRepliesAndFlags() {
        val comment = CommentMapper.toDomain(commentDto())
        TerminalReport.expectEquals(feature, "cmt-1", comment.id)
        TerminalReport.expectEquals(feature, 1, comment.replies.size)
        TerminalReport.expectEquals(feature, "rep-1", comment.replies.first().id)
        TerminalReport.expectTrue(feature, comment.isMine, "mine = true must map to isMine")
        TerminalReport.expectTrue(feature, comment.likedByMe, "liked_by_me must map")
        TerminalReport.expectEquals(feature, 2, comment.replyCount)
        TerminalReport.expectEquals(feature, "cursor-2", comment.nextRepliesCursor)
        TerminalReport.step(feature, "ThreadCommentDto -> ThreadComment")
    }

    @Test
    fun replyMapsOnItsOwn() {
        val reply = CommentMapper.toDomain(replyDto())
        TerminalReport.expectEquals(feature, "rep-1", reply.id)
        TerminalReport.expectEquals(feature, "أحمد سامي", reply.author.displayName)
        TerminalReport.expectTrue(feature, !reply.isMine, "mine = false must map to isMine = false")
        TerminalReport.step(feature, "ThreadReplyDto -> ThreadReply")
    }

    @Test
    fun pageKeepsPagingFlags() {
        val page = CommentMapper.toDomain(
            ThreadPageDto(
                comments = listOf(commentDto()),
                total_count = 7,
                next_cursor = "cursor-2",
                has_more = true
            )
        )
        TerminalReport.expectEquals(feature, 1, page.comments.size)
        TerminalReport.expectEquals(feature, 7, page.totalCount)
        TerminalReport.expectEquals(feature, "cursor-2", page.nextCursor)
        TerminalReport.expectTrue(feature, page.hasMore, "has_more must map")
        TerminalReport.step(feature, "ThreadPageDto -> ThreadPage")
    }

    @Test
    fun repliesPageKeepsPagingFlags() {
        val page = CommentMapper.toDomain(
            ThreadRepliesPageDto(
                replies = listOf(replyDto()),
                next_cursor = null,
                has_more = false
            )
        )
        TerminalReport.expectEquals(feature, 1, page.replies.size)
        TerminalReport.expectTrue(feature, !page.hasMore, "has_more = false must map")
        TerminalReport.step(feature, "ThreadRepliesPageDto -> ThreadRepliesPage")
    }

    @Test
    fun hasMoreRepliesIsADomainRule() {
        val comment = CommentMapper.toDomain(commentDto())
        TerminalReport.expectTrue(feature, comment.hasMoreReplies, "one loaded reply of two must say there are more")
        TerminalReport.step(feature, "hasMoreReplies")
    }

    private fun actor() = SocialActorDto(
        id = "actor-ahmed",
        display_name = "أحمد سامي",
        subtitle = "خريج · نظم المعلومات ٢٠٢٤",
        initial = "أ",
        actor_type = "person",
        verified = true,
        can_publish = false
    )

    private fun replyDto() = ThreadReplyDto(
        id = "rep-1",
        author = actor(),
        body = "رد",
        posted_at = Iso8601.format(FIXED_MILLIS),
        like_count = 1,
        liked_by_me = false,
        mine = false
    )

    private fun commentDto() = ThreadCommentDto(
        id = "cmt-1",
        author = actor(),
        body = "تعليق",
        posted_at = Iso8601.format(FIXED_MILLIS),
        like_count = 4,
        liked_by_me = true,
        mine = true,
        replies = listOf(replyDto()),
        reply_count = 2,
        next_replies_cursor = "cursor-2"
    )

    private companion object {
        const val FIXED_MILLIS = 1_767_600_000_000L
    }
}
