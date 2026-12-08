package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeProgramRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProgramScenario
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus
import com.example.alumni_connect_ai_redesign.feature.registration.presentation.RegistrationDetailViewModel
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

/** تفاصيل التسجيل: التحميل، حوار الإلغاء، والإلغاء. */
class RegistrationDetailViewModelTest {

    private val feature = "RegistrationDetailViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: ProgramScenario = ProgramScenario.DEFAULT) =
        RegistrationDetailViewModel(
            programRepository = FakeProgramRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
            registrationId = "reg-python-2027"
        )

    @Test
    fun initLoadsTheRegistration() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.registration != null, "the registration must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun theCancelDialogOpensAndDismisses() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onCancelRequested()
        TerminalReport.expectTrue(feature, vm.state.value.isCancelDialogVisible, "the dialog must open")
        TerminalReport.step(feature, "onCancelRequested")

        vm.onCancelDismissed()
        TerminalReport.expectTrue(feature, !vm.state.value.isCancelDialogVisible, "the dialog must close")
        TerminalReport.step(feature, "onCancelDismissed")
    }

    @Test
    fun confirmingTheCancelMarksTheRegistrationCancelled() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onCancelRequested()
        vm.onCancelConfirmed()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isCancelling, "cancelling must settle")
        TerminalReport.expectTrue(feature, vm.state.value.actionError == null, "no action error on the happy path")
        TerminalReport.expectEquals(
            feature,
            RegistrationStatus.CANCELLED,
            vm.state.value.registration?.status
        )
        TerminalReport.expectTrue(
            feature,
            !vm.state.value.isCancelDialogVisible,
            "the dialog must close after cancelling"
        )
        TerminalReport.step(feature, "onCancelConfirmed")
    }

    @Test
    fun failureSetsTheError() = runTest(dispatcher) {
        val vm = viewModel(ProgramScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
