package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.ApplicationScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicationRepository
import com.example.alumni_connect_ai_redesign.feature.apply.presentation.ApplyEvent
import com.example.alumni_connect_ai_redesign.feature.apply.presentation.ApplyViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** التقديم على فرصة: التحميل، اختيار السيرة، الموافقة، والإرسال. */
class ApplyViewModelTest {

    private val feature = "ApplyViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: ApplicationScenario = ApplicationScenario.DEFAULT) = ApplyViewModel(
        applicationRepository = FakeApplicationRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        opportunityId = "op-1",
        savedState = SavedStateHandle()
    )

    @Test
    fun initLoadsTargetAndCvLibrary() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.target != null, "the target must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.cvDocuments.isNotEmpty(), "the CV library must load")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun submitWithoutConsentIsRejectedBeforeTheRepository() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.errors.isNotEmpty(), "the missing consent must be an error")
        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "nothing was submitted")
        TerminalReport.step(feature, "submit with no consent")
    }

    @Test
    fun aFilledDraftSubmitsAndEmitsSubmitted() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val cv = vm.state.value.cvDocuments.first()
        vm.onCvSelected(cv.id)
        vm.onNoteChange("مهتم بالفرصة")
        vm.onConsentChange(true)
        TerminalReport.expectEquals(feature, cv.id, vm.state.value.selectedCvId)
        TerminalReport.expectTrue(feature, vm.state.value.consentAccepted, "consent must be recorded")

        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.errors.isEmpty(), "a filled draft has no errors")
        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "submitting must settle")
        TerminalReport.expectTrue(feature, vm.state.value.submitError == null, "no submit error on the happy path")
        TerminalReport.expectTrue(feature, vm.events.first() is ApplyEvent.Submitted, "Submitted must be emitted")
        TerminalReport.step(feature, "submit -> ApplyEvent.Submitted")
    }

    @Test
    fun aFailingSubmitKeepsTheDraftAndShowsTheError() = runTest(dispatcher) {
        val vm = viewModel(ApplicationScenario.SUBMIT_FAILS)
        advanceUntilIdle()

        vm.onConsentChange(true)
        vm.onNoteChange("ملاحظة")
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "submitting must settle")
        TerminalReport.expectTrue(feature, vm.state.value.submitError != null, "the failure must land in submitError")
        TerminalReport.expectEquals(feature, "ملاحظة", vm.state.value.note)
        TerminalReport.step(feature, "submit under ERROR")
    }

    @Test
    fun retryReloadsAfterAFailedLoad() = runTest(dispatcher) {
        val vm = viewModel(ApplicationScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.loadError != null, "the load failure must be visible")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.loadError != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "retry")
    }
}
