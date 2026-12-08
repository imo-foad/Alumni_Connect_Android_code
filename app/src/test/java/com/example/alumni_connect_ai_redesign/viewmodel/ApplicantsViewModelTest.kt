package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.ApplicantsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicantRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter
import com.example.alumni_connect_ai_redesign.feature.company.presentation.ApplicantsViewModel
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

/** المتقدمون (٤٨ و٤٩): الفلتر، الحالة الفاضية، والصفحات. */
class ApplicantsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "ApplicantsViewModel"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(scenario: ApplicantsScenario = ApplicantsScenario.DEFAULT) =
        ApplicantsViewModel(FakeApplicantRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario))

    @Test
    fun filterReloadsFromTheFirstPage() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 5, vm.state.value.applicants.size)
        vm.onFilterChange(ApplicantFilter.NEW)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 2, vm.state.value.applicants.size)
        vm.onFilterChange(ApplicantFilter.INTERVIEW)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 1, vm.state.value.applicants.size)
    }

    @Test
    fun emptyScenarioIsFrame49() = runTest(dispatcher) {
        val vm = vm(ApplicantsScenario.EMPTY)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.isEmpty, "empty state")
    }

    @Test
    fun loadMoreIsHarmlessOnTheLastPage() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.hasMore, "fake returns one page")
        vm.loadMore()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 5, vm.state.value.applicants.size)
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(ApplicantsScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
