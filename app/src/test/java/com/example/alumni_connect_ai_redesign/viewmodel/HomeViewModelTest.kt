package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeHomeRepository
import com.example.alumni_connect_ai_redesign.data.repository.HomeScenario
import com.example.alumni_connect_ai_redesign.feature.home.presentation.HomeViewModel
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

/** الرئيسية: التحميل، حساب جديد، والفشل. */
class HomeViewModelTest {

    private val feature = "HomeViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsTheSnapshot() = runTest(dispatcher) {
        val vm = HomeViewModel(FakeHomeRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.snapshot != null, "the snapshot must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun aNewProfileStillLoads() = runTest(dispatcher) {
        val vm = HomeViewModel(
            FakeHomeRepository(TestDispatchers, latencyMillis = 0L, scenario = HomeScenario.NEW_PROFILE)
        )
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.snapshot != null, "a new profile still has a snapshot")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "an empty home is not an error")
        TerminalReport.step(feature, "load under NEW_PROFILE")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = HomeViewModel(
            FakeHomeRepository(TestDispatchers, latencyMillis = 0L, scenario = HomeScenario.ERROR)
        )
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
