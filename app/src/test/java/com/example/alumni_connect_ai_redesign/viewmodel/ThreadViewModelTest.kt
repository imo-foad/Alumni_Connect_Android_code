package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.CommentScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommentRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommunityRepository
import com.example.alumni_connect_ai_redesign.feature.community.presentation.ThreadEvent
import com.example.alumni_connect_ai_redesign.feature.community.presentation.ThreadViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.flow.first

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** خيط التعليقات: التحميل، الكتابة، الرد، الإعجاب، الحذف، وخيارات المنشور. */
class ThreadViewModelTest {

    private val feature = "ThreadViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: CommentScenario = CommentScenario.DEFAULT) = ThreadViewModel(
        postId = "post-nile-analyst",
        commentRepository = FakeCommentRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        communityRepository = FakeCommunityRepository(TestDispatchers, latencyMillis = 0L),
        savedState = SavedStateHandle()
    )

    @Test
    fun initLoadsThePostAndComments() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.post != null, "the post must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.comments.isNotEmpty(), "comments must load")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun sendingACommentAppendsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.comments.size

        vm.onDraftChange("تعليق من الاختبار")
        vm.onSend()
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before + 1, vm.state.value.comments.size)
        TerminalReport.expectEquals(feature, "", vm.state.value.draft)
        TerminalReport.expectTrue(feature, !vm.state.value.isSending, "sending must settle")
        TerminalReport.step(feature, "onSend")
    }

    @Test
    fun anEmptyDraftIsADraftError() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onDraftChange("   ")
        vm.onSend()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.draftError != null, "a blank comment must be a draft error")
        TerminalReport.step(feature, "onSend with a blank draft")

        vm.onDraftErrorShown()
        TerminalReport.expectTrue(feature, vm.state.value.draftError == null, "the draft error must clear")
        TerminalReport.step(feature, "onDraftErrorShown")
    }

    @Test
    fun replyingTargetsOneComment() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val comment = vm.state.value.comments.first()

        vm.onStartReply(comment.id)
        TerminalReport.expectEquals(feature, comment.id, vm.state.value.replyingToId)
        TerminalReport.step(feature, "onStartReply")

        vm.onCancelReply()
        TerminalReport.expectTrue(feature, vm.state.value.replyingToId == null, "cancelling must clear the target")
        TerminalReport.step(feature, "onCancelReply")
    }

    @Test
    fun loadingRepliesClearsItsPerItemGate() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val comment = vm.state.value.comments.first()

        vm.onLoadReplies(comment.id)
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            comment.id !in vm.state.value.loadingRepliesFor,
            "the replies gate must clear"
        )
        TerminalReport.step(feature, "onLoadReplies")
    }

    @Test
    fun likingACommentClearsItsGate() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val comment = vm.state.value.comments.first()
        val before = comment.likedByMe

        vm.onToggleCommentLike(comment.id)
        advanceUntilIdle()

        val after = vm.state.value.comments.first { it.id == comment.id }
        TerminalReport.expectTrue(feature, after.likedByMe != before, "the comment like must flip")
        TerminalReport.expectTrue(
            feature,
            comment.id !in vm.state.value.busyCommentIds,
            "the per-comment gate must clear"
        )
        TerminalReport.step(feature, "onToggleCommentLike")
    }

    @Test
    fun deletingMyOwnCommentRemovesIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onDraftChange("تعليق هيتمسح")
        vm.onSend()
        advanceUntilIdle()
        val mine = vm.state.value.comments.last()
        val before = vm.state.value.comments.size

        vm.onDeleteComment(mine.id)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, before - 1, vm.state.value.comments.size)
        TerminalReport.step(feature, "onDeleteComment")
    }

    @Test
    fun postActionsAndShareWork() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onOpenPostActions()
        TerminalReport.expectTrue(feature, vm.state.value.postActionsVisible, "the post sheet must open")
        vm.onDismissPostActions()
        TerminalReport.expectTrue(feature, !vm.state.value.postActionsVisible, "the post sheet must close")
        TerminalReport.step(feature, "onOpenPostActions / onDismissPostActions")

        vm.onSharePost()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is ThreadEvent.Share, "onSharePost must emit Share")
        TerminalReport.step(feature, "onSharePost -> Share")
    }

    @Test
    fun postLikeAndReportSettle() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onTogglePostLike()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isPostBusy, "the post like gate must clear")
        TerminalReport.step(feature, "onTogglePostLike")

        vm.onReportPost()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is ThreadEvent.Notice, "reporting must emit Notice")
        TerminalReport.step(feature, "onReportPost -> Notice")
    }

    @Test
    fun failureSetsTheError() = runTest(dispatcher) {
        val vm = viewModel(CommentScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
