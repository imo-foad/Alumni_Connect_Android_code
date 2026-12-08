package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProfileScenario
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.SkillsViewModel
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

/** المهارات: التحميل، المحرّر، الحفظ، والحذف. */
class SkillsViewModelTest {

    private val feature = "SkillsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: ProfileScenario = ProfileScenario.DEFAULT) = SkillsViewModel(
        FakeProfileRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
    )

    @Test
    fun initLoadsTheSkills() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.items.isNotEmpty(), "skills must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun addingASkillRunsTheEditor() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.items.size

        vm.onAddClick()
        TerminalReport.expectTrue(feature, vm.state.value.editor != null, "the editor must open")
        TerminalReport.step(feature, "onAddClick")

        vm.onNameChange("Kotlin")
        vm.onLevelChange(SkillLevel.ADVANCED)
        vm.onYearsChange("3")
        TerminalReport.expectEquals(feature, "Kotlin", vm.state.value.editor?.name)
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, vm.state.value.editor?.level)

        vm.onEditorConfirm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "saving must settle")
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "the editor must close")
        TerminalReport.expectEquals(feature, before + 1, vm.state.value.items.size)
        TerminalReport.expectTrue(feature, vm.state.value.notice != null, "a notice must be shown")
        TerminalReport.step(feature, "onEditorConfirm")
    }

    @Test
    fun anInvalidEditorIsRejectedLocally() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAddClick()
        vm.onNameChange("")
        vm.onYearsChange("999")
        vm.onEditorConfirm()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.editor?.nameError == true, "a blank name must be an error")
        TerminalReport.expectTrue(feature, vm.state.value.editor?.yearsError == true, "999 years must be an error")
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "nothing must reach the repository")
        TerminalReport.step(feature, "onEditorConfirm with bad values")

        vm.onEditorDismiss()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "dismiss must close the editor")
        TerminalReport.step(feature, "onEditorDismiss")
    }

    @Test
    fun editingAnExistingSkillPrefillsTheEditor() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val skill = vm.state.value.items.first()

        vm.onEditClick(skill)
        TerminalReport.expectEquals(feature, skill.id, vm.state.value.editor?.skillId)
        TerminalReport.expectEquals(feature, skill.name, vm.state.value.editor?.name)
        TerminalReport.step(feature, "onEditClick")

        vm.onEditorConfirm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "saving must settle")
        TerminalReport.expectTrue(feature, vm.state.value.notice != null, "a notice must be shown")
        TerminalReport.step(feature, "onEditorConfirm on an existing skill")
    }

    @Test
    fun deletingASkillAsksFirst() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val skill = vm.state.value.items.first()
        val before = vm.state.value.items.size

        vm.onDeleteClick(skill)
        TerminalReport.expectEquals(feature, skill.id, vm.state.value.deleteTarget?.id)
        TerminalReport.step(feature, "onDeleteClick")

        vm.onDeleteConfirm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "deleting must settle")
        TerminalReport.expectEquals(feature, before - 1, vm.state.value.items.size)
        TerminalReport.step(feature, "onDeleteConfirm")

        vm.onDeleteClick(skill)
        vm.onDeleteDismiss()
        TerminalReport.expectTrue(feature, vm.state.value.deleteTarget == null, "dismiss must clear the target")
        TerminalReport.step(feature, "onDeleteDismiss")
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
