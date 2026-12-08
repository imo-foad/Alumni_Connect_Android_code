package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealProjectsRepository
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المشاريع الحقيقية: القراءة، الإدراج، والحذف. */
class RealProjectsRepositoryTest {

    private val feature = "RealProjects"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val projectId = "bbbbbbbb-1111-2222-3333-444444444444"

    private val projectRows = """[{"id":"$projectId","title":"لوحة مبيعات Power BI",
        "description":"مشروع تخرج","reference_url":null}]"""

    private fun repo(transport: ScriptedTransport) = RealProjectsRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun projectsComeBackWithTheirDescription() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, projectRows)
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadProjects())

        TerminalReport.expectEquals(feature, 1, list.size)
        TerminalReport.expectEquals(feature, "لوحة مبيعات Power BI", list[0].title)
        TerminalReport.expectEquals(feature, "مشروع تخرج", list[0].description)
        TerminalReport.expectEquals(feature, "", list[0].referenceUrl)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/projects?"),
            "unexpected URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "projects read")
    }

    @Test
    fun addingAProjectPostsTitleDescriptionAndLink() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(201, "")
            .respond(200, projectRows)

        TerminalReport.expectSuccess(
            feature,
            repo(transport).addProject("تطبيق مواعيد", "مشروع جانبي", "https://example.com/app")
        )
        TerminalReport.expectEquals(feature, base + "rest/v1/projects", transport.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\"graduate_id\":\"$uid\",\"title\":\"تطبيق مواعيد\"," +
                "\"description\":\"مشروع جانبي\",\"reference_url\":\"https://example.com/app\"}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "project inserted")
    }

    @Test
    fun aBlankTitleNeverReachesTheNetwork() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("PROJECT_TITLE_REQUIRED"),
            failureOf(repo(ScriptedTransport()).addProject("   ", "x", ""))
        )
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun deletingAProjectFiltersByItsId() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(204, "")
            .respond(200, "[]")

        val after = TerminalReport.expectSuccess(feature, repo(transport).deleteProject(projectId))
        TerminalReport.expectTrue(feature, after.isEmpty(), "the list must come back empty")
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("rest/v1/projects?id=eq.$projectId"),
            "unexpected delete URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "project deleted")
    }
}
