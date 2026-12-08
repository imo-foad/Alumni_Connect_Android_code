package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProfileScenario
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.CareerViewModel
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

/** المسار المهني: التحميل، حوار الوظيفة الحالية، والحفظ. */
class CareerViewModelTest {

    private val feature = "CareerViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: ProfileScenario = ProfileScenario.DEFAULT) = CareerViewModel(
        FakeProfileRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
    )

    @Test
    fun initLoadsTheHistory() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.history != null, "the history must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun addingAPastRoleAppendsItToTheHistory() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.history?.entries?.size ?: 0

        vm.onAddPastClick()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.pastRoleDialogOpen,
            "the past-role dialog must open"
        )

        vm.onPastDialogConfirm(listOf("Junior Analyst", "Nile Apps", "2019", "2021"))
        advanceUntilIdle()

        TerminalReport.expectTrue(
            feature,
            !vm.state.value.pastRoleDialogOpen,
            "the dialog must close after saving"
        )
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "the save must settle")
        TerminalReport.expectEquals(
            feature,
            before + 1,
            vm.state.value.history?.entries?.size
        )
        TerminalReport.expectTrue(
            feature,
            vm.state.value.history?.entries?.any { it.endYear == 2021 } == true,
            "the new row must carry its end year"
        )
        TerminalReport.step(feature, "add past role")
    }

    @Test
    fun aBackwardsYearRangeIsRejectedWithoutSaving() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.history?.entries?.size ?: 0

        vm.onAddPastClick()
        vm.onPastDialogConfirm(listOf("Junior Analyst", "Nile Apps", "2021", "2019"))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.history?.entries?.size)
        TerminalReport.expectTrue(
            feature,
            vm.state.value.actionError != null,
            "a backwards range must be reported"
        )
        TerminalReport.step(feature, "backwards range")
    }

    @Test
    fun theDialogOpensSavesAndReportsANotice() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAddCurrentClick()
        TerminalReport.expectTrue(feature, vm.state.value.dialogOpen, "the dialog must open")
        TerminalReport.step(feature, "onAddCurrentClick")

        vm.onDialogConfirm(listOf("مهندس برمجيات", "شركة تجريبية", "2026"))
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "saving must settle")
        TerminalReport.expectTrue(feature, vm.state.value.notice, "a notice must be shown")
        TerminalReport.expectTrue(feature, vm.state.value.actionError == null, "no action error on the happy path")
        TerminalReport.step(feature, "onDialogConfirm")

        vm.onNoticeShown()
        TerminalReport.expectTrue(feature, !vm.state.value.notice, "the notice must clear")
        TerminalReport.step(feature, "onNoticeShown")
    }

    @Test
    fun aBadYearKeepsTheDialogOpen() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAddCurrentClick()
        vm.onDialogConfirm(listOf("مهندس", "شركة", "سنة غير رقمية"))
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.dialogOpen, "an unparsable year must not close the dialog")
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "nothing must be saved")
        TerminalReport.step(feature, "onDialogConfirm with a bad year")

        vm.onDialogDismiss()
        TerminalReport.expectTrue(feature, !vm.state.value.dialogOpen, "dismiss must close the dialog")
        TerminalReport.step(feature, "onDialogDismiss")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = viewModel(ProfileScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
