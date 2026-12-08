package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CompanyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyDashboardViewModel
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

/** اللوحة: شركة موثّقة (٣٩)، ومن غير شركة (طريق ٤١)، وخطأ. */
class CompanyDashboardViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "CompanyDashboardViewModel"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(scenario: CompanyScenario) =
        CompanyDashboardViewModel(FakeCompanyRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario))

    @Test
    fun verifiedCompanyShowsStats() = runTest(dispatcher) {
        val vm = vm(CompanyScenario.DEFAULT)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.dashboard?.profile?.verification?.canPublish == true, "verified")
        TerminalReport.expectEquals(feature, 5, vm.state.value.dashboard?.stats?.newApplicants)
        TerminalReport.expectTrue(feature, !vm.state.value.hasNoCompany, "has company")
        TerminalReport.step(feature, "verified")
    }

    @Test
    fun pendingCompanyIsNotPublishable() = runTest(dispatcher) {
        val vm = vm(CompanyScenario.PENDING)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.dashboard?.profile?.verification?.canPublish == false, "publishing locked")
    }

    @Test
    fun noCompanyOpensTheCreatePath() = runTest(dispatcher) {
        val vm = vm(CompanyScenario.NO_COMPANY)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.hasNoCompany && vm.state.value.error == null, "no company, not an error")
    }

    @Test
    fun errorCanBeRetried() = runTest(dispatcher) {
        val vm = vm(CompanyScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "still error")
        TerminalReport.step(feature, "error")
    }
}
