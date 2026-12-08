package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProfileScenario
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfessionalDialog
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfessionalViewModel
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

/** الملف المهني: الحوارات، المسودات، والحفظ. */
class ProfessionalViewModelTest {

    private val feature = "ProfessionalViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: ProfileScenario = ProfileScenario.DEFAULT) = ProfessionalViewModel(
        FakeProfileRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
    )

    @Test
    fun initLoadsTheProfile() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.profile != null, "the profile must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun theDialogsOpenAndDismiss() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onOpenStatusDialog()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.dialog != ProfessionalDialog.NONE,
            "the status dialog must open"
        )
        TerminalReport.step(feature, "onOpenStatusDialog")

        vm.onDismissDialog()
        TerminalReport.expectEquals(feature, ProfessionalDialog.NONE, vm.state.value.dialog)
        TerminalReport.step(feature, "onDismissDialog")

        vm.onOpenLocationDialog()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.dialog != ProfessionalDialog.NONE,
            "the location dialog must open"
        )
        TerminalReport.step(feature, "onOpenLocationDialog")
    }

    @Test
    fun draftsFollowTheEdits() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onStatusSelected(EmploymentStatus.EMPLOYED)
        TerminalReport.expectEquals(feature, EmploymentStatus.EMPLOYED, vm.state.value.statusDraft)
        TerminalReport.step(feature, "onStatusSelected")

        vm.onLocationChanged("المنصورة")
        TerminalReport.expectEquals(feature, "المنصورة", vm.state.value.locationDraft)
        TerminalReport.step(feature, "onLocationChanged")

        vm.onToggleMode(WorkMode.REMOTE)
        TerminalReport.expectTrue(feature, WorkMode.REMOTE in vm.state.value.modesDraft, "the mode must be added")
        vm.onToggleMode(WorkMode.REMOTE)
        TerminalReport.expectTrue(
            feature,
            WorkMode.REMOTE !in vm.state.value.modesDraft,
            "toggling again must remove it"
        )
        TerminalReport.step(feature, "onToggleMode twice")
    }

    @Test
    fun savingADirtyDraftReportsANotice() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onStatusSelected(EmploymentStatus.EMPLOYED)
        vm.onLocationChanged("المنصورة")
        vm.onToggleMode(WorkMode.HYBRID)
        vm.onSave()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "saving must settle")
        TerminalReport.expectTrue(feature, vm.state.value.savedNotice, "a notice must be shown")
        TerminalReport.expectTrue(feature, vm.state.value.saveError == null, "no save error on the happy path")
        TerminalReport.step(feature, "onSave")

        vm.onSavedNoticeShown()
        TerminalReport.expectTrue(feature, !vm.state.value.savedNotice, "the notice must clear")
        TerminalReport.step(feature, "onSavedNoticeShown")
    }

    @Test
    fun anEmptyLocationCannotBeSaved() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onLocationChanged("")
        vm.onSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "an invalid draft must not reach the network")
        TerminalReport.expectTrue(feature, !vm.state.value.savedNotice, "nothing must be saved")
        TerminalReport.step(feature, "onSave with a blank location")
    }

    @Test
    fun cancelAndFailureBehave() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onStatusSelected(EmploymentStatus.STUDENT)
        vm.onCancel()
        TerminalReport.expectEquals(
            feature,
            vm.state.value.profile?.employmentStatus,
            vm.state.value.statusDraft
        )
        TerminalReport.step(feature, "onCancel")

        val failing = viewModel(ProfileScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, failing.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
