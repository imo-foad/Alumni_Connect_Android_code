package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CommunityScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCommunityRepository
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CommunityFeedEvent
import com.example.alumni_connect_ai_redesign.feature.community.presentation.CommunityFeedViewModel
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

/** تغذية المجتمع: التحميل، الإعجاب، خيارات المنشور، والمشاركة. */
class CommunityFeedViewModelTest {

    private val feature = "CommunityFeedViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: CommunityScenario = CommunityScenario.DEFAULT) =
        CommunityFeedViewModel(
            FakeCommunityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
        )

    @Test
    fun initLoadsTheFeed() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.posts.isNotEmpty(), "posts must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun togglingALikeFlipsOnlyThatPost() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val post = vm.state.value.posts.first()
        val before = post.likedByMe
        vm.onToggleLike(post.id)
        advanceUntilIdle()

        val after = vm.state.value.posts.first { it.id == post.id }
        TerminalReport.expectTrue(feature, after.likedByMe != before, "the like must flip")
        TerminalReport.expectTrue(feature, vm.state.value.busyPostId == null, "the per-post gate must clear")
        TerminalReport.step(feature, "onToggleLike")
    }

    @Test
    fun postActionsOpenAndClose() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val post = vm.state.value.posts.first()
        vm.onOpenActions(post.id)
        TerminalReport.expectEquals(feature, post.id, vm.state.value.actionsPostId)
        TerminalReport.step(feature, "onOpenActions")

        vm.onDismissActions()
        TerminalReport.expectTrue(feature, vm.state.value.actionsPostId == null, "the sheet must close")
        TerminalReport.step(feature, "onDismissActions")
    }

    @Test
    fun sharingEmitsTheShareEvent() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onShare(vm.state.value.posts.first().id)
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is CommunityFeedEvent.Share,
            "onShare must emit Share"
        )
        TerminalReport.step(feature, "onShare -> Share")
    }

    @Test
    fun refreshAndLoadMoreSettle() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.refresh()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isRefreshing, "refresh must settle")
        TerminalReport.step(feature, "refresh")

        vm.loadMore()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isLoadingMore, "loadMore must settle")
        TerminalReport.step(feature, "loadMore")
    }

    @Test
    fun congratulatingClearsItsGate() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onCongratulate()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isCongratulating, "the congratulate gate must clear")
        TerminalReport.step(feature, "onCongratulate")
    }

    @Test
    fun reportEmitsANoticeAndKeepsTheFeed() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val count = vm.state.value.posts.size

        vm.onReport(vm.state.value.posts.first().id)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is CommunityFeedEvent.Notice, "report must emit Notice")
        TerminalReport.expectEquals(feature, count, vm.state.value.posts.size)
        TerminalReport.step(feature, "onReport -> Notice")
    }

    @Test
    fun theUnavailablePathsStayQuiet() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onSaveUnavailable()
        vm.onDiscoverMembers()
        vm.onSearchUnavailable()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "these paths must not push an error state")
        TerminalReport.expectTrue(feature, vm.state.value.posts.isNotEmpty(), "the feed must survive them")
        TerminalReport.step(feature, "save / discover / search unavailable")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = viewModel(CommunityScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
