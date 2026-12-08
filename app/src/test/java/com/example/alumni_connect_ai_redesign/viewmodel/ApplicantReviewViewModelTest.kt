package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.ApplicantsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicantRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantReviewEvent
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantReviewViewModel
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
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

/** المراجعة (٥٠): القرار المختار، الانتقالات المسموحة، والمشاهد للقراءة فقط. */
class ApplicantReviewViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "ApplicantReviewViewModel"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(
        applicantId: String = "app-2",
        scenario: ApplicantsScenario = ApplicantsScenario.DEFAULT,
        saved: SavedStateHandle = SavedStateHandle()
    ) = ApplicantReviewViewModel(
        FakeApplicantRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        saved,
        applicantId
    )

    @Test
    fun saveIsDisabledUntilTheSelectionChanges() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, ApplicantStatus.REVIEW, vm.state.value.selected)
        TerminalReport.expectTrue(feature, !vm.state.value.canSave, "no change, no save")
        vm.onSelect(ApplicantStatus.INTERVIEW)
        TerminalReport.expectTrue(feature, vm.state.value.canSave, "changed selection can save")
        TerminalReport.step(feature, "selection")
    }

    @Test
    fun disallowedTransitionIsFlagged() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onSelect(ApplicantStatus.ACCEPTED)
        TerminalReport.expectTrue(feature, vm.state.value.selectionNotAllowed, "flagged")
        TerminalReport.expectTrue(feature, !vm.state.value.canSave, "cannot save")
    }

    @Test
    fun savingEmitsAndUpdatesTheDetail() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onSelect(ApplicantStatus.SHORTLISTED)
        vm.save()
        vm.save()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, ApplicantStatus.SHORTLISTED, vm.state.value.detail?.status)
        TerminalReport.expectTrue(feature, vm.events.first() is ApplicantReviewEvent.Saved, "saved event")
        TerminalReport.expectTrue(feature, !vm.state.value.canSave, "nothing left to save")
    }

    @Test
    fun selectionSurvivesANewViewModel() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val vm = vm(saved = saved)
        advanceUntilIdle()
        vm.onSelect(ApplicantStatus.INTERVIEW)
        TerminalReport.expectEquals(feature, "INTERVIEW", saved.get<String>("decision_selected"))
    }

    @Test
    fun viewerIsReadOnly() = runTest(dispatcher) {
        val vm = vm(scenario = ApplicantsScenario.VIEWER)
        advanceUntilIdle()
        vm.onSelect(ApplicantStatus.INTERVIEW)
        TerminalReport.expectTrue(feature, !vm.state.value.canSave, "viewer cannot save")
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(scenario = ApplicantsScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
