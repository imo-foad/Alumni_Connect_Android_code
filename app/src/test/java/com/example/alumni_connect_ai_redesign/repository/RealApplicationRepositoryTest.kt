package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.data.repository.RealApplicationRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealApplicationRepositoryTest {

    private val feature = "RealApplication"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private val idA = "11111111-1111-1111-1111-111111111111"
    private val app1 = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val reg1 = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
    private val cv1 = "cccccccc-cccc-cccc-cccc-cccccccccccc"

    private fun repo(transport: ScriptedTransport) = RealApplicationRepository(
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)
    )

    private fun opp(type: String = "JOB", requiresCv: Boolean = false) =
        """{"id":"$idA","type":"$type","title":"Junior Android Developer","company_name":"Nile Apps (sample)",
        "organizer_name":null,"requires_cv":$requiresCv}"""

    private fun appRow(status: String) =
        """{"id":"$app1","status":"$status","applied_at":"2026-11-20T10:00:00+00:00","opportunity_id":"$idA",
        "cv_document_id":"$cv1","opportunities":${opp()},
        "cv_documents":{"id":"$cv1","storage_path":"u/CV.pdf","size_bytes":1024,"is_active":true,
        "parse_status":"DONE","uploaded_at":"2026-11-19T10:00:00+00:00"},
        "application_status_history":[
        {"new_status":"UNDER_REVIEW","changed_at":"2026-11-21T10:00:00+00:00"},
        {"new_status":"SUBMITTED","changed_at":"2026-11-20T10:00:00+00:00"},
        {"new_status":"SHORTLISTED","changed_at":"2026-11-22T10:00:00+00:00"}]}"""

    private fun regRow(status: String) =
        """{"id":"$reg1","status":"$status","registered_at":"2026-11-20T10:00:00+00:00","opportunity_id":"$idA",
        "opportunities":${opp("TRAINING")},
        "event_registration_status_history":[{"new_status":"REGISTERED","changed_at":"2026-11-20T10:00:00+00:00"}]}"""

    private fun draft(cv: String?, note: String) = ApplicationDraft(idA, cv, note, consentAccepted = true)

    @Test
    fun targetMapsTheOpportunityRow() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[" + opp(requiresCv = true) + "]")
        val target = TerminalReport.expectSuccess(feature, repo(transport).loadTarget(idA))
        TerminalReport.expectEquals(feature, OpportunityKind.JOB, target.kind)
        TerminalReport.expectEquals(feature, "Nile Apps (sample)", target.organizationName)
        TerminalReport.expectEquals(feature, "#11111111", target.referenceCode)
        TerminalReport.expectEquals(feature, true, target.requiresCv)
        val url = transport.requests[0].url
        TerminalReport.expectTrue(feature, url.startsWith("http://10.0.2.2:54321/rest/v1/opportunities?"), "path")
        TerminalReport.expectTrue(feature, url.contains("id=eq.$idA"), "id filter")
        TerminalReport.step(feature, "target")
    }

    @Test
    fun cvLibraryMapsFiles() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(
            200,
            """[{"id":"$cv1","storage_path":"u/CV_Sara.pdf","size_bytes":219136,"is_active":true,
            "parse_status":"DONE","uploaded_at":"2026-11-20T10:00:00.123456+00:00"},
            {"id":"dddddddd-dddd-dddd-dddd-dddddddddddd","storage_path":"u/CV_Data.docx","size_bytes":98304,
            "is_active":false,"parse_status":"PENDING","uploaded_at":"2026-11-12T10:00:00+00:00"}]"""
        )
        val library = TerminalReport.expectSuccess(feature, repo(transport).loadCvLibrary())
        TerminalReport.expectEquals(feature, listOf("CV_Sara.pdf", "CV_Data.docx"), library.map { it.fileName })
        TerminalReport.expectEquals(feature, listOf(214, 96), library.map { it.sizeKb })
        TerminalReport.expectEquals(feature, listOf(true, false), library.map { it.isActive })
        TerminalReport.expectEquals(feature, listOf(true, false), library.map { it.isParsed })
        TerminalReport.expectEquals(feature, PostgresTimestamp.parseMillis("2026-11-20T10:00:00.123456+00:00"), library[0].uploadedAtEpochMillis)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("order=uploaded_at.desc"), "order")
        TerminalReport.step(feature, "cv library")
    }

    @Test
    fun submitJobCallsTheRpcThenReadsTheApplication() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(200, """{"id":"$app1","status":"SUBMITTED"}""")
            .respond(200, "[" + appRow("SHORTLISTED") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).submit(draft(cv1, "hello")))
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "POST", rpc.method)
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/apply_for_job", rpc.url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_opportunity_id\":\"$idA\",\"p_cv_document_id\":\"$cv1\",\"p_note\":\"hello\"}",
            rpc.body
        )
        TerminalReport.expectEquals(feature, app1, application.id)
        TerminalReport.expectEquals(feature, ApplicationStatus.SHORTLISTED, application.status)
        TerminalReport.expectEquals(
            feature,
            listOf(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED),
            application.events.map { it.status }
        )
        TerminalReport.expectEquals(feature, cv1, application.attachedCv?.id)
        TerminalReport.step(feature, "submit job, history sorted and collapsed")

        val bare = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(200, """{"id":"$app1"}""")
            .respond(200, "[" + appRow("SUBMITTED") + "]")
        TerminalReport.expectSuccess(feature, repo(bare).submit(draft(null, "")))
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", bare.requests[1].body)
        TerminalReport.step(feature, "no cv and no note are omitted")
    }

    @Test
    fun submitTrainingRegistersForTheEvent() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + opp("TRAINING") + "]")
            .respond(200, """{"id":"$reg1","status":"REGISTERED"}""")
            .respond(200, "[]")
            .respond(200, "[" + regRow("REGISTERED") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).submit(draft(null, "")))
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/register_for_event", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", rpc.body)
        TerminalReport.expectEquals(feature, reg1, application.id)
        TerminalReport.expectEquals(feature, OpportunityKind.PROGRAM, application.target.kind)
        TerminalReport.expectEquals(feature, ApplicationStatus.SUBMITTED, application.status)
        TerminalReport.step(feature, "training registration shown as an application")
    }

    @Test
    fun serverRuleErrorsKeepTheirCode() = runBlocking<Unit> {
        val missingCv = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(422, """{"code":"PT422","message":"CV_REQUIRED","details":null}""")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "CV_REQUIRED")),
            repo(missingCv).submit(draft(null, ""))
        )
        val again = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(409, """{"code":"PT409","message":"ALREADY_APPLIED"}""")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Conflict(code = "ALREADY_APPLIED")),
            repo(again).submit(draft(cv1, ""))
        )
        TerminalReport.step(feature, "CV_REQUIRED and ALREADY_APPLIED codes")
    }

    @Test
    fun withdrawApplicationCallsTheRpc() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + appRow("SUBMITTED") + "]")
            .respond(200, """{"id":"$app1","status":"WITHDRAWN"}""")
            .respond(200, "[" + appRow("WITHDRAWN") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).withdraw(app1))
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/withdraw_application", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_application_id\":\"$app1\"}", rpc.body)
        TerminalReport.expectEquals(feature, ApplicationStatus.WITHDRAWN, application.status)
        TerminalReport.step(feature, "withdraw application")
    }

    @Test
    fun withdrawRegistrationCancelsTheEventRegistration() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[]")
            .respond(200, "[" + regRow("REGISTERED") + "]")
            .respond(200, """{"id":"$reg1","status":"CANCELLED"}""")
            .respond(200, "[]")
            .respond(200, "[" + regRow("CANCELLED") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).withdraw(reg1))
        val rpc = transport.requests[2]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/cancel_event_registration", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", rpc.body)
        TerminalReport.expectEquals(feature, ApplicationStatus.WITHDRAWN, application.status)
        TerminalReport.step(feature, "withdraw registration")
    }

    @Test
    fun unknownAndNonUuidIdsAreNotFound() = runBlocking<Unit> {
        val none = ScriptedTransport()
        val repository = repo(none)
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "application_not_found")),
            repository.loadApplication("app-data-analyst")
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "opportunity_not_found")),
            repository.loadTarget("opp-data-analyst")
        )
        TerminalReport.expectEquals(feature, 0, none.requests.size)
        val empty = ScriptedTransport().respond(200, "[]").respond(200, "[]")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "application_not_found")),
            repo(empty).loadApplication(app1)
        )
        TerminalReport.step(feature, "not found without a request, and not found after two empty reads")
    }
}
