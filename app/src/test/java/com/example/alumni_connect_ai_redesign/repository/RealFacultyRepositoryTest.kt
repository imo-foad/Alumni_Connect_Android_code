package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealFacultyRepository
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTitle
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealFacultyRepositoryTest {

    private val feature = "RealFaculty"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val facultyId = "11111111-1111-4111-8111-111111111111"
    private val projectA = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"

    private fun repo(
        transport: ScriptedTransport,
        userId: String? = facultyId
    ) = RealFacultyRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "session-token" }, TestDispatchers),
        currentUserId = { userId }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun profileReadsOnlyTheAuthenticatedFacultyRecord() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"full_name":"Dr. Rami (Synthetic Faculty)"}]""")
            .respond(200, """[{"department":"Computer Science","specialization":"Distributed Systems","academic_title":"PROFESSOR"}]""")

        val profile = TerminalReport.expectSuccess(feature, repo(transport).loadProfile())

        TerminalReport.expectEquals(feature, "Dr. Rami (Synthetic Faculty)", profile.displayName)
        TerminalReport.expectEquals(feature, "Computer Science", profile.department)
        TerminalReport.expectEquals(feature, "Distributed Systems", profile.specialization)
        TerminalReport.expectEquals(feature, AcademicTitle.PROFESSOR, profile.academicTitle)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/profiles?") &&
                transport.requests[0].url.contains("id=eq.$facultyId"),
            "profile read must be scoped to the auth user id"
        )
        TerminalReport.expectTrue(
            feature,
            transport.requests[1].url.startsWith(base + "rest/v1/faculty_academic_records?") &&
                transport.requests[1].url.contains("profile_id=eq.$facultyId"),
            "academic record read must explicitly use auth.uid()"
        )
        TerminalReport.step(feature, "faculty profile is scoped to the signed-in identity")
    }

    @Test
    fun missingFacultyRowIsNotFoundForThePresentationEmptyState() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"full_name":"Dr. Rami (Synthetic Faculty)"}]""")
            .respond(200, "[]")

        val failure = failureOf(repo(transport).loadProfile())
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("FACULTY_RECORD_NOT_FOUND"),
            failure
        )
        TerminalReport.step(feature, "missing faculty row is reported as a typed empty-state condition")
    }

    @Test
    fun projectsAreFilteredBySupervisorAndMappedWithStudentNamesAndPagination() = runBlocking<Unit> {
        val rows = """[
            {"id":"$projectA","title":"Graduation dashboard","term":"2026/2027","status":"in_progress","progress_percent":65,
             "students":[{"student_name":"Student A"},{"student_name":"Student B"}]},
            {"id":"bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb","title":"Academic analytics","term":"2026/2027","status":"completed","progress_percent":100,
             "students":[{"student_name":"Student C"}]},
            {"id":"cccccccc-cccc-4ccc-8ccc-cccccccccccc","title":"Third project","term":"2026/2027","status":"in_progress","progress_percent":20,
             "students":[]}
        ]"""
        val transport = ScriptedTransport().respond(200, rows)

        val page = TerminalReport.expectSuccess(
            feature,
            repo(transport).loadProjects(PageRequest(limit = 2))
        )

        TerminalReport.expectEquals(feature, 2, page.items.size)
        TerminalReport.expectEquals(feature, true, page.hasMore)
        TerminalReport.expectEquals(feature, "2", page.nextCursor)
        TerminalReport.expectEquals(feature, listOf("Student A", "Student B"), page.items[0].students)
        TerminalReport.expectEquals(feature, FacultyProjectStatus.IN_PROGRESS, page.items[0].status)
        TerminalReport.expectEquals(feature, 65, page.items[0].progressPercent)
        TerminalReport.expectEquals(feature, FacultyProjectStatus.COMPLETED, page.items[1].status)
        val url = transport.requests.single().url
        TerminalReport.expectTrue(feature, url.startsWith(base + "rest/v1/graduation_projects?"), "graduation projects endpoint")
        TerminalReport.expectTrue(feature, url.contains("supervisor_profile_id=eq.$facultyId"), "supervisor filter")
        TerminalReport.expectTrue(feature, url.contains("limit=3"), "fetch one extra row to detect another page")
        TerminalReport.step(feature, "supervisor project list, nested students and next page")
    }

    @Test
    fun approvingAProjectPatchesOnlyTheOwnedInProgressProjectThenReloadsIt() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"id":"$projectA"}]""")
            .respond(
                200,
                """[{"id":"$projectA","title":"Graduation dashboard","term":"2026/2027",
                   "status":"completed","progress_percent":100,"students":[{"student_name":"Student A"}]}]"""
            )

        val projects = TerminalReport.expectSuccess(feature, repo(transport).approveProject(projectA))

        TerminalReport.expectEquals(feature, 1, projects.size)
        TerminalReport.expectEquals(feature, FacultyProjectStatus.COMPLETED, projects.single().status)
        val patch = transport.requests.first()
        TerminalReport.expectEquals(feature, "PATCH", patch.method)
        TerminalReport.expectTrue(feature, patch.url.contains("id=eq.$projectA"), "project id filter")
        TerminalReport.expectTrue(feature, patch.url.contains("supervisor_profile_id=eq.$facultyId"), "supervisor ownership filter")
        TerminalReport.expectTrue(feature, patch.url.contains("status=eq.in_progress"), "only in-progress projects can be approved")
        val patchBody = MiniJson.asObject(MiniJson.parse(patch.body.orEmpty()))
        TerminalReport.expectEquals(feature, "completed", patchBody?.get("status"))
        TerminalReport.expectEquals(feature, 100L, MiniJson.asLong(patchBody?.get("progress_percent")))
        TerminalReport.step(feature, "completion approval is scoped and the refreshed list is returned")
    }

    @Test
    fun noSessionStopsBeforeAnyNetworkRequest() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        val failure = failureOf(repo(transport, userId = null).loadProfile())

        TerminalReport.expectEquals(feature, AppError.Unauthorized, failure)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "missing auth subject sends no request")
    }
}
