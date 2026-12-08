package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.ActivityScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeActivityRepository
import com.example.alumni_connect_ai_redesign.domain.model.ActivityList
import com.example.alumni_connect_ai_redesign.feature.activity.presentation.ActivityViewModel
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

/** سجل النشاط: التحميل، تبديل القائمة، والعدّاد. */
class ActivityViewModelTest {

    private val feature = "ActivityViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsAndSelectsApplications() = runTest(dispatcher) {
        val vm = ActivityViewModel(FakeActivityRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.expectEquals(feature, ActivityList.APPLICATIONS, vm.state.value.selectedList)
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun selectingAListUpdatesTheSelection() = runTest(dispatcher) {
        val vm = ActivityViewModel(FakeActivityRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        ActivityList.entries.forEach { list ->
            vm.onListSelected(list)
            TerminalReport.expectEquals("$feature/$list", list, vm.state.value.selectedList)
            TerminalReport.step(feature, "onListSelected($list)")
        }
    }

    @Test
    fun countOfReadsTheLoadedFeed() = runTest(dispatcher) {
        val vm = ActivityViewModel(FakeActivityRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        val feed = vm.state.value.feed
        TerminalReport.expectEquals(feature, feed.applications.size, vm.state.value.countOf(ActivityList.APPLICATIONS))
        TerminalReport.expectEquals(feature, feed.registrations.size, vm.state.value.countOf(ActivityList.REGISTRATIONS))
        TerminalReport.expectEquals(feature, feed.saved.size, vm.state.value.countOf(ActivityList.SAVED))
        TerminalReport.step(feature, "countOf for every list")
    }

    @Test
    fun emptyFeedLoadsWithNoError() = runTest(dispatcher) {
        val vm = ActivityViewModel(
            FakeActivityRepository(TestDispatchers, latencyMillis = 0L, scenario = ActivityScenario.EMPTY)
        )
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.error == null, "an empty feed is not an error")
        TerminalReport.expectEquals(feature, 0, vm.state.value.countOf(ActivityList.APPLICATIONS))
        TerminalReport.step(feature, "load under EMPTY")
    }

    @Test
    fun failureSetsTheError() = runTest(dispatcher) {
        val vm = ActivityViewModel(
            FakeActivityRepository(TestDispatchers, latencyMillis = 0L, scenario = ActivityScenario.ERROR)
        )
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
