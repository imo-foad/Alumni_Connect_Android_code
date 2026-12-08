package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeNotificationRepository
import com.example.alumni_connect_ai_redesign.data.repository.NotificationScenario
import com.example.alumni_connect_ai_redesign.feature.notifications.presentation.NotificationsViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الإشعارات: التحميل، التجميع، القراءة، وتحديد الكل. */
class NotificationsViewModelTest {

    private val feature = "NotificationsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: NotificationScenario = NotificationScenario.DEFAULT) =
        NotificationsViewModel(
            FakeNotificationRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
        )

    @Test
    fun initLoadsAndGroups() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.items.isNotEmpty(), "notifications must load")
        TerminalReport.expectTrue(feature, vm.state.value.groups.isNotEmpty(), "the list must be grouped")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun markingOneReadDropsTheUnreadCount() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val unread = vm.state.value.items.first { !it.isRead }
        val before = vm.state.value.unreadCount
        vm.markRead(unread.id)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.unreadCount < before, "the unread count must drop")
        TerminalReport.expectTrue(
            feature,
            vm.state.value.items.first { it.id == unread.id }.isRead,
            "the item must read as read"
        )
        TerminalReport.step(feature, "markRead")
    }

    @Test
    fun markingAllReadEmptiesTheUnreadCount() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.markAllRead()
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, 0, vm.state.value.unreadCount)
        TerminalReport.expectTrue(feature, !vm.state.value.isMarkingAll, "the marking gate must clear")
        TerminalReport.step(feature, "markAllRead")
    }

    @Test
    fun emptyScenarioLoadsEmpty() = runTest(dispatcher) {
        val vm = viewModel(NotificationScenario.EMPTY)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.items.isEmpty(), "EMPTY must load nothing")
        TerminalReport.expectEquals(feature, 0, vm.state.value.unreadCount)
        TerminalReport.step(feature, "load under EMPTY")
    }

    @Test
    fun loadMoreAndFailureBehave() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.loadMore()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isLoadingMore, "loadMore must settle")
        TerminalReport.step(feature, "loadMore")

        val failing = viewModel(NotificationScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, failing.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
