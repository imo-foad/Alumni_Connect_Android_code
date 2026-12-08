package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.CompanyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الشركة: لوحة موثّقة وغير موثّقة، من غير شركة، وإنشاء بحالة PENDING (إطارات ٣٩-٤٢). */
class FakeCompanyRepositoryTest {

    private val feature = "Company"

    private fun repo(scenario: CompanyScenario = CompanyScenario.DEFAULT) =
        FakeCompanyRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun verifiedDashboardMatchesFrame39() = runBlocking<Unit> {
        val dashboard = ok(feature, "loadDashboard") { repo().loadDashboard() }
        TerminalReport.expectEquals(feature, CompanyVerification.VERIFIED, dashboard.profile.verification)
        TerminalReport.expectEquals(feature, listOf(3, 1, 3, 5), dashboard.stats.let { listOf(it.publishedCount, it.draftCount, it.teamCount, it.newApplicants) })
        TerminalReport.expectEquals(feature, 2, dashboard.profile.history.size)
    }

    @Test
    fun pendingCompanyCannotPublish() = runBlocking<Unit> {
        val access = ok(feature, "loadAccess PENDING") { repo(CompanyScenario.PENDING).loadAccess() }
        TerminalReport.expectTrue(feature, !access.verification.canPublish, "pending must not publish")
    }

    @Test
    fun viewerRoleComesFromTheServer() = runBlocking<Unit> {
        val access = ok(feature, "loadAccess VIEWER") { repo(CompanyScenario.VIEWER).loadAccess() }
        TerminalReport.expectEquals(feature, CompanyRole.VIEWER, access.role)
    }

    @Test
    fun noCompanyThenCreateStartsPendingAndOnlyOnce() = runBlocking<Unit> {
        val repo = repo(CompanyScenario.NO_COMPANY)
        failed(feature, "loadDashboard NO_COMPANY") { repo.loadDashboard() }
        val created = ok(feature, "createCompany") { repo.createCompany(CompanyDraft(name = " Nile ", website = "https://")) }
        TerminalReport.expectEquals(feature, CompanyVerification.PENDING, created.verification)
        TerminalReport.expectEquals(feature, "Nile", created.name)
        TerminalReport.expectTrue(feature, created.website == null, "bare https:// is not a website")
        failed(feature, "createCompany twice") { repo.createCompany(CompanyDraft(name = "Again")) }
        val dashboard = ok(feature, "loadDashboard after create") { repo.loadDashboard() }
        TerminalReport.expectEquals(feature, 1, dashboard.stats.teamCount)
    }

    @Test
    fun errorScenarioFails() = runBlocking<Unit> {
        failed(feature, "loadProfile ERROR") { repo(CompanyScenario.ERROR).loadProfile() }
    }
}
