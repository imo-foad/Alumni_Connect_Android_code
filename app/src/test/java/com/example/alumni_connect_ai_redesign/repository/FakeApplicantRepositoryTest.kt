package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.repository.ApplicantsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeApplicantRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المتقدمون: قائمة الشركة كلها، فلتر، صفحات، وقرار يحدّد السيرفر انتقالاته (إطارات ٤٨-٥٠). */
class FakeApplicantRepositoryTest {

    private val feature = "Applicants"

    private fun repo(scenario: ApplicantsScenario = ApplicantsScenario.DEFAULT) =
        FakeApplicantRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun filtersMatchTheSegmentedControl() = runBlocking<Unit> {
        val repo = repo()
        TerminalReport.expectEquals(feature, 5, ok(feature, "ALL") { repo.loadApplicants(ApplicantFilter.ALL) }.items.size)
        TerminalReport.expectEquals(feature, 2, ok(feature, "NEW") { repo.loadApplicants(ApplicantFilter.NEW) }.items.size)
        TerminalReport.expectEquals(feature, 1, ok(feature, "REVIEW") { repo.loadApplicants(ApplicantFilter.REVIEW) }.items.size)
        TerminalReport.expectEquals(feature, 1, ok(feature, "INTERVIEW") { repo.loadApplicants(ApplicantFilter.INTERVIEW) }.items.size)
    }

    @Test
    fun pagingWalksAllItemsOnce() = runBlocking<Unit> {
        val repo = repo()
        val first = ok(feature, "page 1") { repo.loadApplicants(ApplicantFilter.ALL, PageRequest(limit = 2)) }
        TerminalReport.expectTrue(feature, first.hasMore && first.items.size == 2, "first page has more")
        val second = ok(feature, "page 2") { repo.loadApplicants(ApplicantFilter.ALL, PageRequest(first.nextCursor, 2)) }
        val third = ok(feature, "page 3") { repo.loadApplicants(ApplicantFilter.ALL, PageRequest(second.nextCursor, 2)) }
        TerminalReport.expectTrue(feature, !third.hasMore && third.items.size == 1, "last page")
        TerminalReport.expectEquals(feature, listOf(1, 2, 3, 4, 5), (first.items + second.items + third.items).map { it.number })
    }

    @Test
    fun ageDaysFollowFrame48() = runBlocking<Unit> {
        val ages = ok(feature, "ALL") { repo().loadApplicants(ApplicantFilter.ALL) }.items.map { it.ageDays }
        TerminalReport.expectEquals(feature, listOf(0, 1, 3, 7, 16), ages)
    }

    @Test
    fun emptyScenarioIsFrame49() = runBlocking<Unit> {
        TerminalReport.expectTrue(feature, ok(feature, "EMPTY") { repo(ApplicantsScenario.EMPTY).loadApplicants(ApplicantFilter.ALL) }.items.isEmpty(), "empty")
    }

    @Test
    fun detailHasCvHistoryAndAllowedNext() = runBlocking<Unit> {
        val detail = ok(feature, "loadApplicant") { repo().loadApplicant("app-2") }
        TerminalReport.expectEquals(feature, "CV_2026.pdf", detail.cv?.fileName)
        TerminalReport.expectEquals(feature, 190, detail.cv?.sizeKb)
        TerminalReport.expectEquals(feature, 2, detail.history.size)
        TerminalReport.expectEquals(feature, ApplicantStatus.REVIEW, detail.status)
        TerminalReport.expectTrue(feature, detail.canMoveTo(ApplicantStatus.INTERVIEW) && !detail.canMoveTo(ApplicantStatus.ACCEPTED), "server transitions")
    }

    @Test
    fun decisionFollowsServerTransitions() = runBlocking<Unit> {
        val repo = repo()
        failed(feature, "REVIEW -> ACCEPTED not allowed") { repo.decide("app-2", ApplicantStatus.ACCEPTED) }
        val updated = ok(feature, "REVIEW -> INTERVIEW") { repo.decide("app-2", ApplicantStatus.INTERVIEW) }
        TerminalReport.expectEquals(feature, ApplicantStatus.INTERVIEW, updated.status)
        TerminalReport.expectEquals(feature, 3, updated.history.size)
        val accepted = ok(feature, "INTERVIEW -> ACCEPTED") { repo.decide("app-2", ApplicantStatus.ACCEPTED) }
        TerminalReport.expectTrue(feature, accepted.allowedNext.isEmpty(), "accepted is final")
        failed(feature, "after final") { repo.decide("app-2", ApplicantStatus.REJECTED) }
    }

    @Test
    fun viewerIsReadOnlyAndErrorsSurface() = runBlocking<Unit> {
        val viewer = repo(ApplicantsScenario.VIEWER)
        TerminalReport.expectTrue(feature, !ok(feature, "viewer detail") { viewer.loadApplicant("app-2") }.canDecide, "viewer read-only")
        failed(feature, "viewer decide") { viewer.decide("app-2", ApplicantStatus.INTERVIEW) }
        failed(feature, "unknown") { repo().loadApplicant("nope") }
        failed(feature, "ERROR") { repo(ApplicantsScenario.ERROR).loadApplicants(ApplicantFilter.ALL) }
    }
}
