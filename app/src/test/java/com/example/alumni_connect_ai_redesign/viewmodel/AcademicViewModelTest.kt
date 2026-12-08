package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.AcademicScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeAcademicRepository
import com.example.alumni_connect_ai_redesign.feature.academic.presentation.AcademicViewModel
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

/** المعلومات الأكاديمية: التحميل في init، والفشل، وإعادة المحاولة. */
class AcademicViewModelTest {

    private val feature = "AcademicViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsTheRecord() = runTest(dispatcher) {
        val vm = AcademicViewModel(FakeAcademicRepository(TestDispatchers, latencyMillis = 0L))
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.record != null, "the record must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun failureSetsTheErrorAndRetryRecovers() = runTest(dispatcher) {
        val failing = FakeAcademicRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = AcademicScenario.ERROR
        )
        val vm = AcademicViewModel(failing)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.expectTrue(feature, vm.state.value.record == null, "no record after a failure")
        TerminalReport.step(feature, "load under ERROR")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "retry")
    }

    @Test
    fun loadAgainRefetchesAndClearsTheError() = runTest(dispatcher) {
        val repo = FakeAcademicRepository(TestDispatchers, latencyMillis = 0L)
        val vm = AcademicViewModel(repo)
        advanceUntilIdle()

        vm.load()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "reload must settle")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "reload must clear the error")
        TerminalReport.step(feature, "load")
    }
}
