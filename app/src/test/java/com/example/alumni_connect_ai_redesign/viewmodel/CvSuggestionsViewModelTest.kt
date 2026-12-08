package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CvScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCvRepository
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.feature.cv.presentation.CvSuggestionsViewModel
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

/** اقتراحات السيرة: النوع، القرار لكل اقتراح، والتأكيد. */
class CvSuggestionsViewModelTest {

    private val feature = "CvSuggestionsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: CvScenario = CvScenario.DEFAULT) = CvSuggestionsViewModel(
        cvRepository = FakeCvRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        cvId = FakeCvRepository.CV_ACTIVE_ID
    )

    @Test
    fun initLoadsTheSuggestionSet() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.set != null, "the set must be in state")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun selectingATypeUpdatesTheTab() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        CvSuggestionType.entries.forEach { type ->
            vm.onTypeSelected(type)
            TerminalReport.expectEquals("$feature/$type", type, vm.state.value.selectedType)
            TerminalReport.step(feature, "onTypeSelected($type)")
        }
    }

    @Test
    fun decidingASuggestionUpdatesTheSet() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val suggestion = vm.state.value.set!!.suggestions.first()
        vm.onDecide(suggestion.id, CvSuggestionDecision.ACCEPTED)
        advanceUntilIdle()

        val after = vm.state.value.set!!.suggestions.first { it.id == suggestion.id }
        TerminalReport.expectEquals(feature, CvSuggestionDecision.ACCEPTED, after.decision)
        TerminalReport.expectTrue(feature, !vm.state.value.isDeciding, "deciding must settle")
        TerminalReport.step(feature, "onDecide(ACCEPTED)")
    }

    @Test
    fun editingASkillLevelGoesThroughTheEditor() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val skill = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.SKILL }
        vm.onEditRequested(skill.id)
        val editor = vm.state.value.editor
        TerminalReport.expectTrue(feature, editor != null, "the editor must open")
        TerminalReport.expectEquals(feature, SkillLevel.BEGINNER, editor?.level)

        val opened = vm.state.value.editor!!
        vm.onEditorChange(opened.copy(level = SkillLevel.ADVANCED))
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, vm.state.value.editor?.level)

        vm.onEditorSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "the editor closes after a save")
        val after = vm.state.value.set!!.suggestions.first { it.id == skill.id }
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, after.fields.level)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.PENDING, after.decision)
        TerminalReport.step(feature, "edit -> save keeps the decision pending")
    }

    @Test
    fun dismissingTheEditorClearsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val skill = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.SKILL }
        vm.onEditRequested(skill.id)
        vm.onEditorDismiss()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "dismiss clears the editor")
        TerminalReport.step(feature, "dismiss")
    }

    @Test
    fun acceptingAnIncompleteItemOpensTheEditor() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val item = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.EXPERIENCE }
        TerminalReport.expectTrue(feature, item.needsReview, "the fake experience is missing its end date")
        vm.onDecide(item.id, CvSuggestionDecision.ACCEPTED)
        advanceUntilIdle()
        val editor = vm.state.value.editor
        TerminalReport.expectTrue(feature, editor != null, "accepting a needs-review item opens the editor")
        TerminalReport.expectEquals(feature, item.id, editor?.suggestionId)
        TerminalReport.expectEquals(
            feature,
            CvSuggestionDecision.PENDING,
            vm.state.value.set!!.suggestions.first { it.id == item.id }.decision
        )
        TerminalReport.step(feature, "accept -> editor instead of a server error")
    }

    @Test
    fun savingAnExperienceEditMakesItConfirmable() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val item = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.EXPERIENCE }
        vm.onEditRequested(item.id)
        val editor = vm.state.value.editor!!
        vm.onEditorSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.editor?.errors?.isNotEmpty() == true,
            "a missing end date shows a validation error and no save happens"
        )
        vm.onEditorChange(editor.copy(endDate = "2026-01-01"))
        vm.onEditorSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "a valid edit saves and closes")
        val after = vm.state.value.set!!.suggestions.first { it.id == item.id }
        TerminalReport.expectTrue(feature, !after.needsReview, "the item is complete after the edit")
        TerminalReport.expectEquals(feature, "2026-01-01", after.fields.endDate)
        vm.onDecide(item.id, CvSuggestionDecision.ACCEPTED)
        advanceUntilIdle()
        TerminalReport.expectEquals(
            feature,
            CvSuggestionDecision.ACCEPTED,
            vm.state.value.set!!.suggestions.first { it.id == item.id }.decision
        )
        TerminalReport.step(feature, "edit -> save -> accept")
    }

    @Test
    fun confirmingReportsTheAcceptedCount() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onConfirm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isConfirming, "confirming must settle")
        TerminalReport.expectTrue(feature, vm.state.value.confirmedCount != null, "the confirmed count must be set")
        TerminalReport.step(feature, "onConfirm")
    }

    @Test
    fun failureSetsTheError() = runTest(dispatcher) {
        val vm = viewModel(CvScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
