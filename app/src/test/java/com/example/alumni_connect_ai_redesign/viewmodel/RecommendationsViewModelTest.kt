package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.repository.FakeRecommendationRepository
import com.example.alumni_connect_ai_redesign.data.repository.RecommendationScenario
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository
import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationsEvent
import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationsViewModel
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

/** التوصيات: التحميل وكل فلتر. */
class RecommendationsViewModelTest {

    private val feature = "RecommendationsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: RecommendationScenario = RecommendationScenario.DEFAULT) =
        RecommendationsViewModel(
            FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
        )

    @Test
    fun initLoadsTheRecommendations() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.items.isNotEmpty(), "recommendations must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun everyFilterReloads() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        RecommendationFilter.entries.forEach { filter ->
            vm.onFilterSelected(filter)
            advanceUntilIdle()
            TerminalReport.expectEquals("$feature/$filter", filter, vm.state.value.filter)
            TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "the filter must finish loading")
            TerminalReport.step(feature, "onFilterSelected($filter)")
        }
    }

    @Test
    fun emptyAndFailureBehave() = runTest(dispatcher) {
        val empty = viewModel(RecommendationScenario.EMPTY)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, empty.state.value.items.isEmpty(), "EMPTY must show nothing")
        TerminalReport.step(feature, "load under EMPTY")

        val failing = viewModel(RecommendationScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, failing.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }

    @Test
    fun openingAPickRecordsAViewSignal() = runTest(dispatcher) {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()
        val first = vm.state.value.items.first()

        vm.onRecommendationOpened(first)
        advanceUntilIdle()

        TerminalReport.expectEquals(
            feature,
            listOf(first.id to RecommendationInteraction.VIEW),
            repo.interactions
        )
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "recording must not touch the screen state")
        TerminalReport.step(feature, "onRecommendationOpened -> VIEW")
    }

    @Test
    fun notInterestedHidesThePickAndRecordsTheSignal() = runTest(dispatcher) {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()
        val first = vm.state.value.items.first()

        vm.onRecommendationLongPressed(first)
        TerminalReport.expectEquals(feature, first.id, vm.state.value.pendingDismiss?.id)
        vm.onDismissCancelled()
        TerminalReport.expectEquals(feature, null, vm.state.value.pendingDismiss)
        TerminalReport.expectTrue(feature, repo.interactions.isEmpty(), "cancel must not record anything")
        TerminalReport.step(feature, "long press then cancel")

        vm.onRecommendationLongPressed(first)
        vm.onNotInterestedConfirmed()
        advanceUntilIdle()

        TerminalReport.expectEquals(
            feature,
            listOf(first.id to RecommendationInteraction.NOT_INTERESTED),
            repo.interactions
        )
        TerminalReport.expectTrue(
            feature,
            vm.state.value.items.none { it.id == first.id },
            "the dismissed pick must leave the list"
        )
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is RecommendationsEvent.Notice,
            "a notice must follow the removal"
        )
        TerminalReport.step(feature, "not interested")

        // تبديل الفلتر بيعيد الطلب من الكاش، والمشيل لازم يفضل مشيل.
        vm.onFilterSelected(RecommendationFilter.JOBS)
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.items.none { it.id == first.id },
            "a filter change must not bring the dismissed pick back"
        )
        TerminalReport.step(feature, "filter keeps it hidden")
    }

    @Test
    fun aFailedSignalPutsThePickBack() = runTest(dispatcher) {
        val fake = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val repo = object : RecommendationRepository by fake {
            override suspend fun recordInteraction(
                opportunityId: String,
                interaction: RecommendationInteraction
            ): AppResult<Unit> = AppResult.Failure(AppError.NoInternet)
        }
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()
        val before = vm.state.value.items.map { it.id }
        val first = vm.state.value.items.first()

        vm.onRecommendationLongPressed(first)
        vm.onNotInterestedConfirmed()
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.items.map { it.id })
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is RecommendationsEvent.Notice,
            "a failed signal must still tell the user"
        )
        TerminalReport.step(feature, "a failed signal restores the pick")
    }

    @Test
    fun explanationOpensOneCardAtATimeAndFilterClosesIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val items = vm.state.value.items
        TerminalReport.expectTrue(feature, items.all { it.explanation != null }, "each pick carries an explanation")

        vm.onToggleExplanation(items[0].id)
        TerminalReport.expectEquals(feature, items[0].id, vm.state.value.expandedId)
        vm.onToggleExplanation(items[1].id)
        TerminalReport.expectEquals(feature, items[1].id, vm.state.value.expandedId)
        vm.onToggleExplanation(items[1].id)
        TerminalReport.expectEquals(feature, null, vm.state.value.expandedId)

        vm.onToggleExplanation(items[0].id)
        vm.onFilterSelected(RecommendationFilter.JOBS)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, null, vm.state.value.expandedId)
        TerminalReport.step(feature, "why section toggle")
    }
}
