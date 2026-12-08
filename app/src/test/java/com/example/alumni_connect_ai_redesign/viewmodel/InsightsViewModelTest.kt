package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository
import com.example.alumni_connect_ai_redesign.data.repository.InsightScenario
import com.example.alumni_connect_ai_redesign.feature.insights.presentation.InsightsViewModel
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

/** تحليلات السوق. */
class InsightsViewModelTest {

    private val feature = "InsightsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsTheInsights() = runTest(dispatcher) {
        val vm = InsightsViewModel(FakeInsightRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.insights != null, "the insights must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = InsightsViewModel(
            FakeInsightRepository(TestDispatchers, latencyMillis = 0L, scenario = InsightScenario.ERROR)
        )
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
