package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.CommentScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommentRepository
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** التعليقات والردود — الخيط كامل من الفتح للرد للحذف. */
class FakeCommentRepositoryTest {

    private val feature = "Thread"

    @Test
    fun defaultScenarioRunsTheWholeThreadFlow() = runBlocking<Unit> {
        val repo = FakeCommentRepository(TestDispatchers, latencyMillis = 0L)

        ok(feature, "loadPost") { repo.loadPost(POST_ID) }
        val page = ok(feature, "loadComments") { repo.loadComments(POST_ID, cursor = null, pageSize = 10) }
        TerminalReport.expectTrue(feature, page.comments.isNotEmpty(), "default must carry comments")

        val first = page.comments.first()
        val replies = ok(feature, "loadReplies(${first.id})") {
            repo.loadReplies(first.id, cursor = null, pageSize = 10)
        }
        TerminalReport.expectTrue(feature, replies.replies.isNotEmpty(), "the first comment must have replies")

        val added = ok(feature, "addComment") {
            repo.addComment(POST_ID, body = "تعليق من الاختبار", actorId = null)
        }
        ok(feature, "addReply(${first.id})") {
            repo.addReply(first.id, body = "رد من الاختبار", actorId = null)
        }
        ok(feature, "toggleCommentLike(${first.id})") { repo.toggleCommentLike(first.id) }
        ok(feature, "reportComment(${first.id})") { repo.reportComment(first.id, "سبب") }
        ok(feature, "deleteComment(${added.id})") { repo.deleteComment(added.id) }
        Unit
    }

    @Test
    fun emptyScenarioReturnsNoComments() = runBlocking<Unit> {
        val repo = FakeCommentRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = CommentScenario.EMPTY
        )
        val page = ok(feature, "loadComments under EMPTY") {
            repo.loadComments(POST_ID, cursor = null, pageSize = 10)
        }
        TerminalReport.expectTrue(feature, page.comments.isEmpty(), "EMPTY must return no comments")
        TerminalReport.expectEquals(feature, 0, page.totalCount)
    }

    @Test
    fun blankCommentIsRejected() = runBlocking<Unit> {
        val repo = FakeCommentRepository(TestDispatchers, latencyMillis = 0L)
        failed(feature, "addComment with a blank body") {
            repo.addComment(POST_ID, body = "   ", actorId = null)
        }
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeCommentRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = CommentScenario.ERROR
        )
        failed(feature, "loadPost under ERROR") { repo.loadPost(POST_ID) }
        failed(feature, "loadComments under ERROR") { repo.loadComments(POST_ID, null, 10) }
        failed(feature, "loadReplies under ERROR") { repo.loadReplies("cmt-1", null, 10) }
        failed(feature, "addComment under ERROR") { repo.addComment(POST_ID, "نص", null) }
        failed(feature, "addReply under ERROR") { repo.addReply("cmt-1", "نص", null) }
        failed(feature, "toggleCommentLike under ERROR") { repo.toggleCommentLike("cmt-1") }
        failed(feature, "reportComment under ERROR") { repo.reportComment("cmt-1", "سبب") }
        failed(feature, "deleteComment under ERROR") { repo.deleteComment("cmt-1") }
    }

    private companion object {
        const val POST_ID = "post-nile-analyst"
    }
}
