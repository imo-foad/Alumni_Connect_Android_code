package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealCredentialsRepository
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الشهادات والدورات الحقيقية: القراءة، الإدراج، والحذف. */
class RealCredentialsRepositoryTest {

    private val feature = "RealCredentials"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val certId = "aaaaaaaa-1111-2222-3333-444444444444"

    private fun repo(transport: ScriptedTransport) = RealCredentialsRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    private val certRows = """[{"id":"$certId","title":"Google Data Analytics",
        "issuer":"Google","issue_date":"2025-04-01"}]"""

    @Test
    fun certificationsComeBackWithTheirYear() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, certRows)
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadCertifications())

        TerminalReport.expectEquals(feature, 1, list.size)
        TerminalReport.expectEquals(feature, "Google Data Analytics", list[0].title)
        TerminalReport.expectEquals(feature, "Google", list[0].issuer)
        TerminalReport.expectEquals(feature, 2025, list[0].year)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/certifications?"),
            "unexpected URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "certifications read")
    }

    @Test
    fun addingACertificationPostsTheFirstOfJanuary() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(201, "")
            .respond(200, certRows)

        TerminalReport.expectSuccess(
            feature,
            repo(transport).addCertification("Power BI", "Microsoft", 2026)
        )
        TerminalReport.expectEquals(feature, base + "rest/v1/certifications", transport.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\"graduate_id\":\"$uid\",\"title\":\"Power BI\",\"issuer\":\"Microsoft\"," +
                "\"issue_date\":\"2026-01-01\"}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "certification inserted")
    }

    @Test
    fun aBlankTitleNeverReachesTheNetwork() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("CREDENTIAL_TITLE_REQUIRED"),
            failureOf(repo(ScriptedTransport()).addCertification("   ", "Google", null))
        )
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun deletingACertificationFiltersByItsId() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(204, "")
            .respond(200, "[]")

        val after = TerminalReport.expectSuccess(feature, repo(transport).deleteCertification(certId))
        TerminalReport.expectTrue(feature, after.isEmpty(), "the list must come back empty")
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("rest/v1/certifications?id=eq.$certId"),
            "unexpected delete URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "certification deleted")
    }

    @Test
    fun aCourseKeepsItsProviderAndYear() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, """[{"id":"$certId",
            "title":"Python","provider":"Coursera","completion_date":"2024-02-01",
            "duration":"6 weeks"}]""")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadCourses())

        TerminalReport.expectEquals(feature, "Coursera", list[0].provider)
        TerminalReport.expectEquals(feature, 2024, list[0].year)
        TerminalReport.expectEquals(feature, "6 weeks", list[0].duration)
        TerminalReport.step(feature, "courses read")
    }
}
