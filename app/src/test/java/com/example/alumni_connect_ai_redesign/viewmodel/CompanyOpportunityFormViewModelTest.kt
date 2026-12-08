package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.CompanyOpportunitiesScenario
import com.example.alumni_connect_ai_redesign.data.repository.CompanyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityFieldError
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunityFormEvent
import com.example.alumni_connect_ai_redesign.feature.company.presentation.OpportunityFormMode
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyOpportunityFormViewModel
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

/** نموذج الفرصة (٤٦ و٤٧): النشر لـ JOB فقط، والتدريب بيتحفظ مسودة، والموجود للعرض فقط. */
class CompanyOpportunityFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "CompanyOpportunityFormViewModel"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(
        opportunityId: String? = null,
        scenario: CompanyOpportunitiesScenario = CompanyOpportunitiesScenario.DEFAULT,
        company: CompanyScenario = CompanyScenario.DEFAULT,
        saved: SavedStateHandle = SavedStateHandle()
    ) = CompanyOpportunityFormViewModel(
        FakeCompanyOpportunityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        FakeCompanyRepository(TestDispatchers, latencyMillis = 0L, scenario = company),
        saved,
        opportunityId
    )

    @Test
    fun createStartsWithJobAndPublishEnabled() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, OpportunityFormMode.CREATE, vm.state.value.mode)
        TerminalReport.expectTrue(feature, vm.state.value.canPublish, "verified owner can publish a job")
        vm.onKindChange(OpportunityKind.INTERNSHIP)
        TerminalReport.expectTrue(feature, !vm.state.value.canPublish, "internship cannot publish")
    }

    @Test
    fun missingTitleBlocksPublishAndShowsTheError() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onDescriptionChange("desc")
        vm.publish()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, setOf(CompanyOpportunityFieldError.TITLE_REQUIRED), vm.state.value.fieldErrors)
        TerminalReport.expectTrue(feature, !vm.state.value.canPublish, "publish stays disabled after the error")
        vm.onTitleChange("Data Analyst")
        TerminalReport.expectTrue(feature, vm.state.value.canPublish, "error clears and publish returns")
        TerminalReport.step(feature, "validation")
    }

    @Test
    fun publishingAJobEmitsPublished() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onTitleChange("Data Analyst")
        vm.onDescriptionChange("Analyse data")
        vm.publish()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is CompanyOpportunityFormEvent.Published, "published event")
    }

    @Test
    fun internshipIsSavedAsDraft() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onKindChange(OpportunityKind.INTERNSHIP)
        vm.onTitleChange("BI Intern")
        vm.onDescriptionChange("Dashboard work")
        vm.save()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is CompanyOpportunityFormEvent.SavedDraft, "saved draft event")
    }

    @Test
    fun unverifiedCompanyCannotPublish() = runTest(dispatcher) {
        val vm = vm(company = CompanyScenario.PENDING)
        advanceUntilIdle()
        vm.onTitleChange("Data Analyst")
        vm.onDescriptionChange("Analyse data")
        TerminalReport.expectTrue(feature, !vm.state.value.canPublish, "publish locked")
        vm.publish()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "nothing submitted")
    }

    @Test
    fun internshipOpensViewOnlyAndJobOpensForEdit() = runTest(dispatcher) {
        val internship = vm(opportunityId = "opp-1")
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, OpportunityFormMode.VIEW, internship.state.value.mode)
        internship.onTitleChange("changed")
        TerminalReport.expectEquals(feature, "BI Intern", internship.state.value.draft.title)

        val job = vm(opportunityId = "opp-2")
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, OpportunityFormMode.EDIT, job.state.value.mode)
        TerminalReport.expectTrue(feature, !job.state.value.canPublish, "edit mode has no publish button")
        TerminalReport.step(feature, "modes")
    }

    @Test
    fun editingSavesChanges() = runTest(dispatcher) {
        val vm = vm(opportunityId = "opp-2")
        advanceUntilIdle()
        vm.onTitleChange("Senior Data Analyst")
        vm.save()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is CompanyOpportunityFormEvent.Updated, "updated event")
    }
}
