package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealActivityRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealHomeRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealProgramRepository
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecordStatus
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealActivityProgramHomeTest {

    private val feature = "RealActivityProgramHome"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private val idA = "11111111-1111-1111-1111-111111111111"
    private val app1 = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val app2 = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"
    private val reg1 = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"

    private fun gateway(transport: ScriptedTransport) =
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)

    private fun titleOf(name: String) =
        """{"title":"$name","company_name":"Nile Analytics","organizer_name":null}"""

    @Test
    fun activityFeedMapsAllThreeLists() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(
                200,
                """[{"id":"$app1","status":"INTERVIEW","applied_at":"2026-11-20T10:00:00+00:00","opportunities":${titleOf("Data Analyst")}},
                {"id":"$app2","status":"SAMPLE_ACCEPTED","applied_at":"2026-11-10T10:00:00+00:00","opportunities":${titleOf("BI Intern")}}]"""
            )
            .respond(
                200,
                """[{"id":"$reg1","status":"WAITLISTED","registered_at":"2026-11-18T10:00:00+00:00","opportunities":${titleOf("SQL Foundations")}},
                {"id":"$idA","status":"CANCELLED","registered_at":"2026-11-17T10:00:00+00:00","opportunities":${titleOf("Power BI")}},
                {"id":"$app2","status":"REGISTERED","registered_at":"2026-11-16T10:00:00+00:00","opportunities":${titleOf("Excel")}}]"""
            )
            .respond(
                200,
                """[{"opportunity_id":"$idA","saved_at":"2026-11-19T10:00:00+00:00","opportunities":${titleOf("Graduate Program")}}]"""
            )
        val feed = TerminalReport.expectSuccess(feature, RealActivityRepository(gateway(transport)).loadFeed())
        TerminalReport.expectEquals(
            feature,
            listOf(ActivityRecordStatus.INTERVIEW, ActivityRecordStatus.ACCEPTED),
            feed.applications.map { it.status }
        )
        TerminalReport.expectEquals(
            feature,
            listOf(ActivityRecordStatus.UNDER_REVIEW, ActivityRecordStatus.WITHDRAWN, ActivityRecordStatus.ACCEPTED),
            feed.registrations.map { it.status }
        )
        TerminalReport.expectEquals(feature, listOf(idA), feed.saved.map { it.id })
        TerminalReport.expectEquals(feature, "N", feed.applications[0].organizationInitial)
        TerminalReport.expectEquals(feature, "Data Analyst", feed.applications[0].title)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("order=applied_at.desc"), "order")
        TerminalReport.step(feature, "applications, registrations and saved")

        val failing = ScriptedTransport().respond(200, "[]").fail(java.io.IOException("down"))
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.NoInternet),
            RealActivityRepository(gateway(failing)).loadFeed()
        )
        TerminalReport.step(feature, "offline")
    }

    private fun program(type: String = "TRAINING") =
        """{"id":"$idA","type":"$type","title":"Python Basics","company_name":null,"organizer_name":"Academy",
        "attendance_mode":"ONLINE","location":null,"start_at":"2026-12-05T09:00:00+00:00","deadline":null,
        "end_at":null,"capacity":20,"registered_count":18,"waitlist_enabled":true,
        "opportunity_skills":[{"skill_id":"PYTHON","skills":{"canonical_name":"Python"}}]}"""

    private val clock = FixedClock(1_795_000_000L)

    @Test
    fun programDetailShowsMyRegistration() = runBlocking<Unit> {
        val registered = ScriptedTransport()
            .respond(200, "[" + program() + "]")
            .respond(200, """[{"id":"$reg1","status":"WAITLISTED"}]""")
        val detail = TerminalReport.expectSuccess(
            feature,
            RealProgramRepository(gateway(registered), clock).loadProgram(idA)
        )
        TerminalReport.expectEquals(feature, RegistrationStatus.WAITLISTED, detail.status)
        TerminalReport.expectEquals(feature, reg1, detail.registrationId)
        TerminalReport.expectEquals(feature, "Online", detail.program.modeShort)
        TerminalReport.expectEquals(feature, "متاح 2 من 20 مقعد", detail.program.seatsNote)
        TerminalReport.expectEquals(feature, listOf("Python"), detail.program.skills)
        TerminalReport.expectEquals(feature, "Academy", detail.program.organizationName)
        TerminalReport.expectEquals(feature, false, detail.program.seatsConfirmed)
        TerminalReport.step(feature, "registered program")

        val none = ScriptedTransport().respond(200, "[" + program() + "]").respond(200, "[]")
        val unregistered = TerminalReport.expectSuccess(
            feature,
            RealProgramRepository(gateway(none), clock).loadProgram(idA)
        )
        TerminalReport.expectEquals(feature, RegistrationStatus.CANCELLED, unregistered.status)
        TerminalReport.expectEquals(feature, null, unregistered.registrationId)
        TerminalReport.step(feature, "no registration")

        val job = ScriptedTransport().respond(200, "[" + program("JOB") + "]").respond(200, "[]")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "program_not_found")),
            RealProgramRepository(gateway(job), clock).loadProgram(idA)
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "program_not_found")),
            RealProgramRepository(gateway(ScriptedTransport()), clock).loadProgram("prog-python")
        )
        TerminalReport.step(feature, "not a training, and non-UUID id")
    }

    private fun registration(status: String, history: String) =
        """{"id":"$reg1","status":"$status","registered_at":"2026-11-20T10:00:00+00:00","opportunity_id":"$idA",
        "opportunities":${program()},"event_registration_status_history":[$history]}"""

    @Test
    fun cancelRegistrationCallsTheRpcAndRereads() = runBlocking<Unit> {
        val registeredEvent = """{"new_status":"REGISTERED","changed_at":"2026-11-20T10:00:00+00:00"}"""
        val cancelledEvent = """{"new_status":"CANCELLED","changed_at":"2026-11-21T10:00:00+00:00"}"""
        val transport = ScriptedTransport()
            .respond(200, "[" + registration("REGISTERED", registeredEvent) + "]")
            .respond(200, """{"id":"$reg1","status":"CANCELLED"}""")
            .respond(200, "[" + registration("CANCELLED", "$cancelledEvent,$registeredEvent") + "]")
        val result = TerminalReport.expectSuccess(
            feature,
            RealProgramRepository(gateway(transport), clock).cancelRegistration(reg1)
        )
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/cancel_event_registration", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", rpc.body)
        TerminalReport.expectEquals(feature, RegistrationStatus.CANCELLED, result.status)
        TerminalReport.expectEquals(feature, false, result.canCancel)
        TerminalReport.expectEquals(
            feature,
            listOf(RegistrationEventTitle.CONFIRMED, RegistrationEventTitle.CANCELLED),
            result.events.map { it.titleRes }
        )
        TerminalReport.step(feature, "cancel registration")
    }

    private fun homeRecommendation() =
        """{"opportunity_id":"$idA","score":88.5,"opportunities":{"id":"$idA","type":"JOB","title":"Data Analyst",
        "company_name":"Nile Analytics","organizer_name":null}}"""

    private fun homeScript(recommendations: String) = ScriptedTransport()
        .respond(200, """[{"full_name":"Sara Hassan (demo)"}]""")
        .respond(200, """[{"major":"Information Systems","department":null}]""")
        .respond(200, """{"profile_completion":{"percent":78,"missing_fields":["skills"]},"skills_count":0}""")
        .respond(200, "[]")
        .respond(200, """[{"id":"$app1"}]""")
        .respond(200, recommendations)

    private val latestApplication =
        """[{"id":"$app1","status":"ACCEPTED","applied_at":"2026-11-20T10:00:00+00:00","opportunities":{"title":"Data Analyst"}}]"""

    @Test
    fun homeIsComposedFromProfileInsightsRecommendationsAndActivity() = runBlocking<Unit> {
        val transport = homeScript("[" + homeRecommendation() + "]").respond(200, latestApplication)
        val repository = RealHomeRepository(gateway(transport)) { "user-1" }
        val home = TerminalReport.expectSuccess(feature, repository.loadHome())
        TerminalReport.expectEquals(feature, "Sara Hassan (demo)", home.displayName)
        TerminalReport.expectEquals(feature, "S", home.avatarInitial)
        TerminalReport.expectEquals(feature, "Information Systems", home.program)
        TerminalReport.expectEquals(feature, 78, home.completion.percent)
        TerminalReport.expectEquals(feature, listOf(CompletionItem.PROJECT, CompletionItem.SKILL), home.completion.missingItems)
        val recommendation = home.recommendations.single()
        TerminalReport.expectEquals(feature, idA, recommendation.id)
        TerminalReport.expectEquals(feature, 89, recommendation.score)
        TerminalReport.expectEquals(feature, RecommendationKind.JOB, recommendation.kind)
        TerminalReport.expectEquals(feature, "Nile Analytics", recommendation.source)
        TerminalReport.expectEquals(feature, ActivityStatus.ACCEPTED, home.latestActivity?.status)
        TerminalReport.expectEquals(feature, app1, home.latestActivity?.id)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("id=eq.user-1"), "profile filter")
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/get_my_insights", transport.requests[2].url)
        TerminalReport.expectTrue(feature, transport.requests[6].url.contains("status=neq.WITHDRAWN"), "skip withdrawn")
        TerminalReport.step(feature, "home composed")
    }

    @Test
    fun emptyRecommendationsTriggerTheRecommendFunctionOnce() = runBlocking<Unit> {
        val transport = homeScript("[]")
            .respond(200, "{}")
            .respond(200, "[" + homeRecommendation() + "]")
            .respond(200, "[]")
        val home = TerminalReport.expectSuccess(
            feature,
            RealHomeRepository(gateway(transport)) { "user-1" }.loadHome()
        )
        TerminalReport.expectEquals(feature, 1, home.recommendations.size)
        TerminalReport.expectEquals(feature, null, home.latestActivity)
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/functions/v1/recommend", transport.requests[6].url)
        TerminalReport.expectEquals(feature, "POST", transport.requests[6].method)
        TerminalReport.step(feature, "recommend called, then re-read")

        val failing = homeScript("[]").respond(500, "{}").respond(200, "[]")
        val still = TerminalReport.expectSuccess(
            feature,
            RealHomeRepository(gateway(failing)) { "user-1" }.loadHome()
        )
        TerminalReport.expectEquals(feature, 0, still.recommendations.size)
        TerminalReport.step(feature, "recommend failure does not break home")
    }

    @Test
    fun homeNeedsASession() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Unauthorized),
            RealHomeRepository(gateway(transport)) { null }.loadHome()
        )
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "no session")
    }
}
