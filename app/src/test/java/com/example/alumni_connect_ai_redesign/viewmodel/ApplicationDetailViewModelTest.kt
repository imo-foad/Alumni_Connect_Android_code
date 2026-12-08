package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.ApplicationScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicationRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.feature.application.presentation.ApplicationDetailViewModel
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

/** تفاصيل الطلب: التحميل، وحوار السحب، والسحب نفسه. */
class ApplicationDetailViewModelTest {

    private val feature = "ApplicationDetailViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsTheApplication() = runTest(dispatcher) {
        val vm = ApplicationDetailViewModel(
            FakeApplicationRepository(TestDispatchers, latencyMillis = 0L),
            applicationId = "app-op-1"
        )
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.application != null, "the application must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.loadError == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun withdrawDialogOpensAndCloses() = runTest(dispatcher) {
        val vm = ApplicationDetailViewModel(
            FakeApplicationRepository(TestDispatchers, latencyMillis = 0L),
            applicationId = "app-op-1"
        )
        advanceUntilIdle()

        vm.onWithdrawClicked()
        TerminalReport.expectTrue(feature, vm.state.value.isWithdrawDialogVisible, "the dialog must open")
        TerminalReport.step(feature, "onWithdrawClicked")

        vm.onWithdrawDismissed()
        TerminalReport.expectTrue(feature, !vm.state.value.isWithdrawDialogVisible, "the dialog must close")
        TerminalReport.step(feature, "onWithdrawDismissed")
    }

    @Test
    fun confirmWithdrawMarksTheApplicationWithdrawn() = runTest(dispatcher) {
        val vm = ApplicationDetailViewModel(
            FakeApplicationRepository(TestDispatchers, latencyMillis = 0L),
            applicationId = "app-op-1"
        )
        advanceUntilIdle()

        vm.onWithdrawClicked()
        vm.confirmWithdraw()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isWithdrawing, "the withdraw must settle")
        TerminalReport.expectTrue(feature, vm.state.value.withdrawError == null, "no withdraw error on the happy path")
        TerminalReport.expectEquals(
            feature,
            ApplicationStatus.WITHDRAWN,
            vm.state.value.application?.status
        )
        TerminalReport.expectTrue(
            feature,
            !vm.state.value.isWithdrawDialogVisible,
            "the dialog must close after withdrawing"
        )
        TerminalReport.step(feature, "confirmWithdraw")
    }

    @Test
    fun failureSetsTheLoadErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = ApplicationDetailViewModel(
            FakeApplicationRepository(TestDispatchers, latencyMillis = 0L, scenario = ApplicationScenario.ERROR),
            applicationId = "app-op-1"
        )
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.loadError != null, "a failure must land in loadError")
        TerminalReport.step(feature, "load under ERROR")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.loadError != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "retry")
    }
}
