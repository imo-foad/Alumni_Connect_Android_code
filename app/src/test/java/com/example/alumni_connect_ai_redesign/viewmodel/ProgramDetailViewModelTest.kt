package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeProgramRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProgramScenario
import com.example.alumni_connect_ai_redesign.feature.program.presentation.ProgramDetailViewModel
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

/** تفاصيل البرنامج. */
class ProgramDetailViewModelTest {

    private val feature = "ProgramDetailViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: ProgramScenario = ProgramScenario.DEFAULT) = ProgramDetailViewModel(
        programRepository = FakeProgramRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        programId = "prog-python-2027"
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
    fun theWaitlistedScenarioStillLoads() = runTest(dispatcher) {
        val vm = viewModel(ProgramScenario.WAITLISTED)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.detail != null, "a waitlisted program still has a detail")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "being waitlisted is not an error")
        TerminalReport.step(feature, "load under WAITLISTED")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = viewModel(ProgramScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
