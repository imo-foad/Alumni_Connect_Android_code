package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.SocialPostCache
import com.example.alumni_connect_ai_redesign.data.repository.RealCommentRepository
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** خيط المنشور الحقيقي: التعليقات، الردود، الحذف، وسلوك الإعجاب غير المدعوم. */
class RealCommentRepositoryTest {

    private val feature = "RealComment"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val post1 = "11111111-1111-1111-1111-111111111111"
    private val c1 = "33333333-3333-3333-3333-333333333333"
    private val r1 = "44444444-4444-4444-4444-444444444444"
    private val actorHuman = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"

    private val actor = SocialActor(
        id = actorHuman,
        displayName = "Sara Ali",
        subtitle = "حساب شخصي",
        initial = "S",
        isOrganization = false,
        isVerified = false,
        canPublish = true
    )

    private val post = CommunityPost(
        id = post1,
        author = actor,
        body = "اول منشور",
        postedAt = AppInstant(0L),
        channelLabel = "منشور مجتمعي",
        mediaUrl = null,
        likeCount = 0,
        commentCount = 5,
        likedByMe = false,
        savedByMe = false
    )

    private fun gateway(transport: ScriptedTransport) =
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)

    private fun repo(
        transport: ScriptedTransport,
        cache: SocialPostCache = SocialPostCache().apply { put(listOf(post)) }
    ) = RealCommentRepository(
        gateway = gateway(transport),
        posts = cache,
        actors = { listOf(actor) }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    private val commentRow = """{"id":"$c1","post_id":"$post1","parent_comment_id":null,
        "actor_id":"$actorHuman","actor_type":"HUMAN","actor_name":"Sara Ali",
        "actor_avatar_url":null,"actor_verified":false,"content":"تعليق",
        "created_at":"2026-11-18T09:05:00+00:00","updated_at":"2026-11-18T09:05:00+00:00",
        "replies_count":1}"""

    private val replyRow = """{"comment_id":"$r1","parent_comment_id":"$c1","post_id":"$post1",
        "actor_id":"$actorHuman","actor_type":"HUMAN","actor_name":"Sara Ali",
        "actor_avatar_url":null,"actor_verified":false,"content":"رد",
        "created_at":"2026-11-18T09:06:00+00:00","updated_at":"2026-11-18T09:06:00+00:00"}"""

    @Test
    fun commentsLoadWithThePostCountAndAKeysetCursor() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[$commentRow]")
        val page = TerminalReport.expectSuccess(feature, repo(transport).loadComments(post1, null, 3))

        val comment = page.comments.single()
        TerminalReport.expectEquals(feature, c1, comment.id)
        TerminalReport.expectEquals(feature, "تعليق", comment.body)
        TerminalReport.expectEquals(feature, 1, comment.replyCount)
        TerminalReport.expectEquals(feature, 5, page.totalCount)
        TerminalReport.expectEquals(feature, false, page.hasMore)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/get_social_post_comments_v3", transport.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_post_id\":\"$post1\",\"p_limit\":3}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "comments page")
    }

    @Test
    fun addCommentUsesTheSelectedActor() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(
            200,
            "{\"comment_id\":\"$c1\",\"post_id\":\"$post1\",\"author_id\":\"$actorHuman\"," +
                "\"content\":\"تعليقي\",\"created_at\":\"2026-11-18T09:07:00+00:00\"}"
        )
        val comment = TerminalReport.expectSuccess(feature, repo(transport).addComment(post1, "تعليقي", null))

        TerminalReport.expectEquals(feature, c1, comment.id)
        TerminalReport.expectEquals(feature, true, comment.isMine)
        TerminalReport.expectEquals(feature, "Sara Ali", comment.author.displayName)
        TerminalReport.expectEquals(
            feature,
            "{\"p_post_id\":\"$post1\",\"p_actor_id\":\"$actorHuman\",\"p_content\":\"تعليقي\"}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "add comment")
    }

    @Test
    fun aReplyReturnsTheParentWithTheNewReplyInside() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[$commentRow]")
            .respond(200, replyRow)
        val repo = repo(transport)
        TerminalReport.expectSuccess(feature, repo.loadComments(post1, null, 3))

        val parent = TerminalReport.expectSuccess(feature, repo.addReply(c1, "رد", null))
        TerminalReport.expectEquals(feature, c1, parent.id)
        TerminalReport.expectEquals(feature, 1, parent.replies.size)
        TerminalReport.expectEquals(feature, r1, parent.replies.single().id)
        TerminalReport.expectEquals(feature, 2, parent.replyCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/reply_to_social_comment_v2", transport.requests[1].url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_comment_id\":\"$c1\",\"p_actor_id\":\"$actorHuman\",\"p_content\":\"رد\"}",
            transport.requests[1].body.orEmpty()
        )
        TerminalReport.step(feature, "reply returns the parent")
    }

    @Test
    fun commentLikesAreNotInTheContractSoTheScreenHidesThem() = runBlocking<Unit> {
        val repo = repo(ScriptedTransport())
        TerminalReport.expectEquals(feature, false, repo.supportsCommentLikes)
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("SOCIAL_COMMENT_LIKES_UNAVAILABLE"),
            failureOf(repo.toggleCommentLike(c1, null))
        )
        TerminalReport.step(feature, "comment likes unsupported")
    }

    @Test
    fun loadPostFallsBackToTheFeedAndThenToNotFound() = runBlocking<Unit> {
        val feedRow = """{"id":"$post1","actor_id":"$actorHuman","actor_type":"HUMAN",
            "actor_name":"Sara Ali","actor_verified":false,"content":"اول منشور",
            "created_at":"2026-11-18T09:00:00+00:00","likes_count":0,"comments_count":5}"""
        val cold = ScriptedTransport().respond(200, "[$feedRow]")
        val found = TerminalReport.expectSuccess(feature, repo(cold, SocialPostCache()).loadPost(post1))
        TerminalReport.expectEquals(feature, post1, found.id)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/get_social_feed_v3", cold.requests[0].url)

        val missing = ScriptedTransport().respond(200, "[]")
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("SOCIAL_POST_NOT_FOUND"),
            failureOf(repo(missing, SocialPostCache()).loadPost(post1))
        )
        TerminalReport.step(feature, "cold cache")
    }

    @Test
    fun deleteSendsTheCommentIdAndDropsIt() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(204, "")
        val deleted = TerminalReport.expectSuccess(feature, repo(transport).deleteComment(c1))
        TerminalReport.expectEquals(feature, c1, deleted)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/delete_social_comment", transport.requests[0].url)
        TerminalReport.expectEquals(feature, "{\"p_comment_id\":\"$c1\"}", transport.requests[0].body.orEmpty())
        TerminalReport.step(feature, "delete comment")
    }
}
