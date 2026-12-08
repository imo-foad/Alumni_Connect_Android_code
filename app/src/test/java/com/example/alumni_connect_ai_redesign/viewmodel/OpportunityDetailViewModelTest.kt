package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.OpportunityScenario
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunityDetailViewModel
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

/** تفاصيل الفرصة: التحميل والحفظ. */
class OpportunityDetailViewModelTest {

    private val feature = "OpportunityDetailViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: OpportunityScenario = OpportunityScenario.DEFAULT) =
        OpportunityDetailViewModel(
            opportunityRepository = FakeOpportunityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
            opportunityId = "opp-data-analyst"
        )

    @Test
    fun initLoadsTheDetail() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.detail != null, "the detail must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun toggleSavedSettles() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.toggleSaved()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "saving must settle")
        TerminalReport.expectTrue(feature, vm.state.value.saveError == null, "no save error on the happy path")
        TerminalReport.step(feature, "toggleSaved")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = viewModel(OpportunityScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
