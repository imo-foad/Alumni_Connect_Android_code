package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CompanyOpportunitiesScenario
import com.example.alumni_connect_ai_redesign.data.repository.CompanyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityFilter
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunitiesEvent
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunitiesViewModel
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

/** الفرص (٤٥): الفلتر، النشر والإغلاق بدون تأكيد، وقفل التدريب الداخلي. */
class CompanyOpportunitiesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "CompanyOpportunitiesViewModel"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(
        scenario: CompanyOpportunitiesScenario = CompanyOpportunitiesScenario.DEFAULT,
        company: CompanyScenario = CompanyScenario.DEFAULT
    ) = CompanyOpportunitiesViewModel(
        FakeCompanyOpportunityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        FakeCompanyRepository(TestDispatchers, latencyMillis = 0L, scenario = company)
    )

    @Test
    fun filterMatchesTheSegmentedControl() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 3, vm.state.value.visible.size)
        vm.onFilterChange(OpportunityFilter.DRAFT)
        TerminalReport.expectEquals(feature, 1, vm.state.value.visible.size)
        vm.onFilterChange(OpportunityFilter.CLOSED)
        TerminalReport.expectEquals(feature, "Backend Engineer", vm.state.value.visible.first().title)
    }

    @Test
    fun internshipCanNeitherPublishNorClose() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val internship = vm.state.value.items.first()
        TerminalReport.expectTrue(feature, !vm.state.value.canPublish(internship), "no publish")
        TerminalReport.expectTrue(feature, !vm.state.value.canEdit(internship), "no edit")
        vm.publish(internship.id)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.DRAFT, vm.state.value.items.first().status)
    }

    @Test
    fun jobCloseUpdatesInPlace() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val job = vm.state.value.items.first { it.title == "Data Analyst" }
        TerminalReport.expectTrue(feature, vm.state.value.canEdit(job), "job editable")
        vm.close(job.id)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.CLOSED, vm.state.value.items.first { it.id == job.id }.status)
        TerminalReport.expectTrue(feature, vm.state.value.busyIds.isEmpty(), "busy cleared")
        TerminalReport.expectTrue(feature, vm.events.first() is CompanyOpportunitiesEvent.Closed, "closed event")
    }

    @Test
    fun unverifiedCompanyCannotPublishFromTheList() = runTest(dispatcher) {
        val vm = vm(company = CompanyScenario.PENDING)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.items.none { vm.state.value.canPublish(it) }, "publish locked")
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(scenario = CompanyOpportunitiesScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
