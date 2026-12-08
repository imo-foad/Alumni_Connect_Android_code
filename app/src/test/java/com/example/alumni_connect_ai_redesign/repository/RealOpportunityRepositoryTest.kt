package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.repository.RealOpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.model.DocumentKind
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentType
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillRequirement
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealOpportunityRepositoryTest {

    private val feature = "RealOpportunity"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    /** 2026-11-18: قبل 2026-12-31 وبعد 2026-11-01. */
    private val clock = FixedClock(1_795_000_000L)

    private val idA = "11111111-1111-1111-1111-111111111111"
    private val idB = "22222222-2222-2222-2222-222222222222"
    private val idC = "33333333-3333-3333-3333-333333333333"

    private fun job(id: String, deadline: String, status: String = "ACTIVE", extra: String = "") =
        """{"id":"$id","type":"JOB","title":"Junior Android Developer","company_name":"Nile Apps (sample)",
        "organizer_name":null,"description":"Build features","status":"$status","location":"Cairo",
        "attendance_mode":"HYBRID","deadline":"$deadline","start_at":null,"end_at":null,
        "created_at":"2026-11-10T08:00:00.250000+00:00","job_details":{"employment_type":"FULL_TIME"},
        "opportunity_skills":[{"skill_id":"KOTLIN","is_required":true,"skills":{"canonical_name":"Kotlin"}},
        {"skill_id":"GIT","is_required":false,"skills":{"canonical_name":"Git"}}]$extra}"""

    private fun training(id: String) =
        """{"id":"$id","type":"TRAINING","title":"Python Basics","company_name":null,"organizer_name":"Academy",
        "description":"","status":"ACTIVE","location":null,"attendance_mode":"ONLINE",
        "deadline":"2026-12-31T10:00:00+00:00","job_details":null,"opportunity_skills":[]}"""

    private fun repo(transport: ScriptedTransport, userId: String? = "user-1") =
        RealOpportunityRepository(
            api = ApiClient(config, transport) { "tok" },
            currentUserId = { userId },
            clock = clock,
            dispatchers = TestDispatchers
        )

    @Test
    fun listMapsRowsAndMarksSavedOnes() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "," + training(idB) + "]")
            .respond(200, """[{"opportunity_id":"$idB"}]""")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunities())
        val first = list[0]
        TerminalReport.expectEquals(feature, OpportunityKind.JOB, first.kind)
        TerminalReport.expectEquals(feature, "Nile Apps (sample)", first.organizationName)
        TerminalReport.expectEquals(feature, "N", first.organizationInitial)
        TerminalReport.expectEquals(feature, "Cairo", first.location)
        TerminalReport.expectEquals(feature, EmploymentType.FULL_TIME, first.employmentType)
        TerminalReport.expectEquals(feature, OpportunityStatus.OPEN, first.status)
        TerminalReport.expectEquals(feature, 1798711200000L, first.deadlineEpochMillis)
        TerminalReport.expectEquals(feature, false, first.isSaved)
        TerminalReport.step(feature, "job row")

        val second = list[1]
        TerminalReport.expectEquals(feature, OpportunityKind.PROGRAM, second.kind)
        TerminalReport.expectEquals(feature, "Academy", second.organizationName)
        TerminalReport.expectEquals(feature, "أونلاين", second.location)
        TerminalReport.expectEquals(feature, EmploymentType.FLEXIBLE, second.employmentType)
        TerminalReport.expectEquals(feature, true, second.isSaved)
        TerminalReport.step(feature, "training row, saved flag")

        val request = transport.requests[0]
        TerminalReport.expectTrue(feature, request.url.startsWith("http://10.0.2.2:54321/rest/v1/opportunities?"), "path")
        TerminalReport.expectTrue(feature, request.url.contains("type=in.%28JOB%2CINTERNSHIP%2CTRAINING%29"), "type filter")
        TerminalReport.expectTrue(feature, request.url.contains("order=created_at.desc"), "order")
        TerminalReport.expectEquals(feature, "Bearer tok", request.headers["Authorization"])
        TerminalReport.step(feature, "list request")
    }

    @Test
    fun closedAndExpiredRowsNeverReachTheCatalogue() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(
                200,
                "[" + job(idA, "2026-11-01T10:00:00+00:00") + "," +
                    job(idB, "2026-12-31T10:00:00+00:00", "CLOSED") + "," +
                    training(idC) + "]"
            )
            .respond(200, "[]")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunities())
        TerminalReport.expectEquals(feature, listOf(idC), list.map { it.id })
        TerminalReport.expectTrue(
            feature,
            list.all { it.status == OpportunityStatus.OPEN },
            "only open rows survive the filter"
        )
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("status=eq.ACTIVE"),
            "the server is asked for active rows only"
        )
        TerminalReport.step(feature, "expired, closed and open rows")
    }

    @Test
    fun missingOptionalColumnsFallBackToTheBasicSelect() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(400, """{"code":"42703","message":"column does not exist"}""")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
            .respond(200, "[]")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
            .respond(200, "[]")
        val repo = repo(transport)
        val list = TerminalReport.expectSuccess(feature, repo.loadOpportunities())
        TerminalReport.expectTrue(feature, list.single().requiresCv, "a job needs a CV when the column is missing")
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("requires_cv"), "first try is extended")
        TerminalReport.expectTrue(feature, !transport.requests[1].url.contains("requires_cv"), "retry is basic")
        repo.loadOpportunities()
        TerminalReport.expectTrue(feature, !transport.requests[3].url.contains("requires_cv"), "the fallback is remembered")
        TerminalReport.step(feature, "select fallback")
    }

    @Test
    fun listErrorsKeepTheirMeaning() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Unauthorized),
            repo(ScriptedTransport().respond(401, """{"code":"PGRST301"}""")).loadOpportunities()
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.MalformedResponse),
            repo(ScriptedTransport().respond(200, "{}")).loadOpportunities()
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.ServerError(500)),
            repo(ScriptedTransport().respond(500, "")).loadOpportunities()
        )
        val empty = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, "[]").respond(200, "[]")).loadOpportunities()
        )
        TerminalReport.expectTrue(feature, empty.isEmpty(), "empty catalogue is an empty list")
        TerminalReport.step(feature, "401, malformed, 5xx, empty")
    }

    @Test
    fun detailCombinesRowEligibilityCvAndOwnedSkills() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00", extra = ",\"requires_cv\":true") + "]")
            .respond(200, "[]")
            .respond(200, "[]")
            .respond(200, """[{"id":"cv-1"}]""")
            .respond(200, """[{"skill_id":"KOTLIN"}]""")
        val detail = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunity(idA))
        TerminalReport.expectEquals(feature, "Build features", detail.description)
        TerminalReport.expectEquals(feature, true, detail.eligibility.isEligible)
        TerminalReport.expectEquals(feature, true, detail.eligibility.hasActiveCv)
        TerminalReport.expectEquals(feature, DocumentKind.ACTIVE_CV, detail.documents.single().kind)
        TerminalReport.expectEquals(
            feature,
            listOf(SkillRequirement("Kotlin", true), SkillRequirement("Git", false)),
            detail.skills
        )
        TerminalReport.step(feature, "detail composition")

        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("id=eq.$idA"), "row filter")
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/rpc/get_opportunity_eligibility",
            transport.requests[2].url
        )
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", transport.requests[2].body)
        TerminalReport.expectTrue(feature, transport.requests[3].url.contains("is_active=eq.true"), "active cv")
        TerminalReport.step(feature, "detail requests")
    }

    @Test
    fun failedEligibilityMakesTheDetailIneligible() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
            .respond(200, "[]")
            .respond(200, """["DEGREE_NOT_ALLOWED"]""")
            .respond(200, "[]")
            .respond(200, "[]")
        val detail = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunity(idA))
        TerminalReport.expectEquals(feature, false, detail.eligibility.isEligible)
        TerminalReport.expectEquals(feature, false, detail.eligibility.hasActiveCv)
        TerminalReport.step(feature, "ineligible, no CV")
    }

    @Test
    fun unknownOrNonUuidIdsAreNotFound() = runBlocking<Unit> {
        val notFound = AppResult.Failure(AppError.Validation(RealOpportunityRepository.OPPORTUNITY_NOT_FOUND_CODE))
        val quiet = ScriptedTransport()
        TerminalReport.expectEquals(feature, notFound, repo(quiet).loadOpportunity("opp-data-analyst"))
        TerminalReport.expectEquals(feature, notFound, repo(quiet).toggleSaved("opp-data-analyst"))
        TerminalReport.expectEquals(feature, 0, quiet.requests.size)
        TerminalReport.expectEquals(feature, notFound, repo(ScriptedTransport().respond(200, "[]")).loadOpportunity(idC))
        TerminalReport.step(feature, "non-uuid sends nothing; empty row = not found")
    }

    @Test
    fun savingInsertsWithTheUserIdAndReturnsTheSavedOpportunity() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[]")
            .respond(201, "")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
        val saved = TerminalReport.expectSuccess(feature, repo(transport, userId = "user-1").toggleSaved(idA))
        TerminalReport.expectEquals(feature, true, saved.isSaved)
        val insert = transport.requests[1]
        TerminalReport.expectEquals(feature, "POST", insert.method)
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/saved_opportunities", insert.url)
        TerminalReport.expectEquals(feature, "{\"graduate_id\":\"user-1\",\"opportunity_id\":\"$idA\"}", insert.body)
        TerminalReport.step(feature, "save")
    }

    @Test
    fun unsavingDeletesByOpportunityId() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"opportunity_id":"$idA"}]""")
            .respond(204, "")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
        val result = TerminalReport.expectSuccess(feature, repo(transport).toggleSaved(idA))
        TerminalReport.expectEquals(feature, false, result.isSaved)
        val delete = transport.requests[1]
        TerminalReport.expectEquals(feature, "DELETE", delete.method)
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/saved_opportunities?opportunity_id=eq.$idA",
            delete.url
        )
        TerminalReport.step(feature, "unsave")
    }

    @Test
    fun savingEdgeCases() = runBlocking<Unit> {
        val noUser = ScriptedTransport().respond(200, "[]")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Unauthorized),
            repo(noUser, userId = null).toggleSaved(idA)
        )
        TerminalReport.expectEquals(feature, 1, noUser.requests.size)

        val duplicate = ScriptedTransport()
            .respond(200, "[]")
            .respond(409, """{"code":"23505"}""")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
        val result = TerminalReport.expectSuccess(feature, repo(duplicate).toggleSaved(idA))
        TerminalReport.expectEquals(feature, true, result.isSaved)

        val offline = ScriptedTransport().respond(200, "[]").fail(java.io.IOException("down"))
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.NoInternet), repo(offline).toggleSaved(idA))
        TerminalReport.step(feature, "no user, duplicate, offline")
    }
}
