package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.OpportunityScenario
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.feature.opportunities.domain.OpportunitySort
import com.example.alumni_connect_ai_redesign.feature.opportunities.presentation.OpportunitiesViewModel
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

/** الفرص: التحميل، البحث، الفلاتر، الترتيب، والحفظ. */
class OpportunitiesViewModelTest {

    private val feature = "OpportunitiesViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: OpportunityScenario = OpportunityScenario.DEFAULT) =
        OpportunitiesViewModel(
            FakeOpportunityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
        )

    @Test
    fun initLoadsAndComputesTheVisibleList() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.all.isNotEmpty(), "opportunities must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.expectTrue(
            feature,
            vm.state.value.visible.size <= vm.state.value.all.size,
            "the visible list is a filter of the loaded list"
        )
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun searchingFiltersTheVisibleList() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val all = vm.state.value.visible.size

        vm.onQueryChange("zzz-no-match-zzz")
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, "zzz-no-match-zzz", vm.state.value.query)
        TerminalReport.expectTrue(feature, vm.state.value.visible.isEmpty(), "a query with no match must empty the list")
        TerminalReport.step(feature, "onQueryChange(no match)")

        vm.onQueryChange("")
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, all, vm.state.value.visible.size)
        TerminalReport.step(feature, "onQueryChange(cleared)")
    }

    @Test
    fun everyFilterAndTheSortToggle() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val sortBefore = vm.state.value.sort
        vm.toggleSort()
        TerminalReport.expectTrue(feature, vm.state.value.sort != sortBefore, "toggleSort must change the sort")
        TerminalReport.step(feature, "toggleSort")

        vm.toggleSavedOnly()
        TerminalReport.expectTrue(feature, vm.state.value.savedOnly, "savedOnly must flip on")
        vm.toggleSavedOnly()
        TerminalReport.expectTrue(feature, !vm.state.value.savedOnly, "savedOnly must flip off")
        TerminalReport.step(feature, "toggleSavedOnly")

        vm.toggleOpenOnly()
        TerminalReport.expectTrue(feature, vm.state.value.openOnly, "openOnly must flip on")
        vm.toggleOpenOnly()
        TerminalReport.expectTrue(feature, !vm.state.value.openOnly, "openOnly must flip off")
        TerminalReport.step(feature, "toggleOpenOnly")

        vm.toggleCvOnly()
        TerminalReport.expectTrue(feature, vm.state.value.cvOnly, "cvOnly must flip on")
        vm.toggleCvOnly()
        TerminalReport.expectTrue(feature, !vm.state.value.cvOnly, "cvOnly must flip off")
        TerminalReport.step(feature, "toggleCvOnly")

        vm.toggleFilters()
        TerminalReport.expectTrue(feature, vm.state.value.showFilters, "the filter sheet must open")
        vm.toggleFilters()
        TerminalReport.expectTrue(feature, !vm.state.value.showFilters, "the filter sheet must close")
        TerminalReport.step(feature, "toggleFilters")
    }

    @Test
    fun changingTheKindFilters() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        OpportunityKind.entries.forEach { kind ->
            vm.onKindChange(kind)
            TerminalReport.expectEquals("$feature/$kind", kind, vm.state.value.kind)
            TerminalReport.expectTrue(
                feature,
                vm.state.value.visible.all { it.kind == kind },
                "every visible item must match $kind"
            )
            TerminalReport.step(feature, "onKindChange($kind)")
        }
    }

    @Test
    fun savingAnItemSettles() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val item = vm.state.value.all.first()
        vm.toggleSaved(item.id)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.saveError == null, "no save error on the happy path")
        TerminalReport.step(feature, "toggleSaved")
    }

    @Test
    fun emptyAndFailureBehave() = runTest(dispatcher) {
        val empty = viewModel(OpportunityScenario.EMPTY)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, empty.state.value.visible.isEmpty(), "EMPTY must show nothing")
        TerminalReport.step(feature, "load under EMPTY")

        val failing = viewModel(OpportunityScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, failing.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
