package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.CompanyOpportunitiesScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** فرص الشركة: التدريب مسودة فقط، والنشر لـ JOB بعد التوثيق (إطارات ٤٥-٤٧). */
class FakeCompanyOpportunityRepositoryTest {

    private val feature = "CompanyOpportunity"

    private fun repo(scenario: CompanyOpportunitiesScenario = CompanyOpportunitiesScenario.DEFAULT) =
        FakeCompanyOpportunityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    private val draft = CompanyOpportunityDraft(title = "QA", description = "Test things")

    @Test
    fun defaultListMatchesFrame45() = runBlocking<Unit> {
        val items = ok(feature, "loadOpportunities") { repo().loadOpportunities() }
        TerminalReport.expectEquals(feature, listOf("BI Intern", "Data Analyst", "Backend Engineer"), items.map { it.title })
        TerminalReport.expectEquals(feature, OpportunityKind.INTERNSHIP, items.first().kind)
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.DRAFT, items.first().status)
    }

    @Test
    fun internshipCanOnlyBeSavedAsDraft() = runBlocking<Unit> {
        val repo = repo()
        val saved = ok(feature, "create internship draft") {
            repo.createOpportunity(draft.copy(kind = OpportunityKind.INTERNSHIP), publish = false)
        }
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.DRAFT, saved.status)
        failed(feature, "publish new internship") { repo.createOpportunity(draft.copy(kind = OpportunityKind.INTERNSHIP), publish = true) }
        failed(feature, "publish internship draft") { repo.publishOpportunity("opp-1") }
        failed(feature, "edit internship") { repo.updateOpportunity("opp-1", draft) }
        failed(feature, "close internship") { repo.closeOpportunity("opp-1") }
    }

    @Test
    fun jobLifecycleDraftPublishedClosed() = runBlocking<Unit> {
        val repo = repo()
        val created = ok(feature, "create job draft") { repo.createOpportunity(draft, publish = false) }
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.DRAFT, created.status)
        val published = ok(feature, "publish") { repo.publishOpportunity(created.id) }
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.PUBLISHED, published.status)
        failed(feature, "publish twice") { repo.publishOpportunity(created.id) }
        val edited = ok(feature, "edit") { repo.updateOpportunity(created.id, draft.copy(title = "QA 2", requiresCv = true)) }
        TerminalReport.expectTrue(feature, edited.requiresCv && edited.title == "QA 2", "edit applied")
        val closed = ok(feature, "close") { repo.closeOpportunity(created.id) }
        TerminalReport.expectEquals(feature, CompanyOpportunityStatus.CLOSED, closed.status)
        failed(feature, "edit closed") { repo.updateOpportunity(created.id, draft) }
    }

    @Test
    fun unverifiedCompanyCannotPublishButCanSaveDrafts() = runBlocking<Unit> {
        val repo = repo(CompanyOpportunitiesScenario.UNVERIFIED)
        failed(feature, "publish new") { repo.createOpportunity(draft, publish = true) }
        ok(feature, "save draft") { repo.createOpportunity(draft, publish = false) }
        Unit
    }

    @Test
    fun unknownIdAndErrorScenario() = runBlocking<Unit> {
        failed(feature, "loadOpportunity unknown") { repo().loadOpportunity("nope") }
        failed(feature, "load ERROR") { repo(CompanyOpportunitiesScenario.ERROR).loadOpportunities() }
        TerminalReport.expectTrue(feature, ok(feature, "load EMPTY") { repo(CompanyOpportunitiesScenario.EMPTY).loadOpportunities() }.isEmpty(), "empty")
    }
}
