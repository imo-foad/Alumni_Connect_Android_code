package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealProfileRepository
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealProfileRepositoryTest {

    private val feature = "RealProfile"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val base = "http://10.0.2.2:54321/"

    private fun repo(transport: ScriptedTransport) = RealProfileRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid }
    )

    private fun graduate(status: String = "SEEKING", prefs: String = """{"work_mode":"HYBRID","preferred_cities":["Cairo"]}""") =
        """{"profile_id":"$uid","college":"Faculty of Computers and Information","department":"Computer Science",
        "major":"Computer Science","graduation_year":2025,"degree":"Bachelor","employment_status":"$status",
        "location":"Cairo","work_preferences":$prefs,"hidden_fields":[]}"""

    private val skillRows = """[
        {"skill_id":"KOTLIN","level":4,"years_experience":2.5,"skills":{"canonical_name":"Kotlin"}},
        {"skill_id":"SQL","level":1,"years_experience":1,"skills":{"canonical_name":"SQL"}},
        {"skill_id":"PYTHON","level":3,"years_experience":0,"skills":{"canonical_name":"Python"}}]"""

    private val careerRows = """[
        {"id":"c-new","company_name":"Nile Apps","job_title":"Android Developer","start_date":"2025-03-01","end_date":null,"is_current":true},
        {"id":"c-old","company_name":"Cairo Soft","job_title":"Intern","start_date":"2023-01-01","end_date":"2025-03-01","is_current":false}]"""

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun profileAndProfessionalComeFromTheRows() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"id":"$uid","full_name":"Sara Hassan","avatar_url":"u/a.png"}]""")
            .respond(200, "[" + graduate() + "]")
            .respond(200, """[{"id":"c1"},{"id":"c2"}]""")
            .respond(200, """[{"skill_id":"KOTLIN","level":4,"years_experience":2,"skills":{"canonical_name":"Kotlin"}}]""")
        val profile = TerminalReport.expectSuccess(feature, repo(transport).loadProfile())
        TerminalReport.expectEquals(feature, "Sara Hassan", profile.fullName)
        TerminalReport.expectEquals(feature, "S", profile.initial)
        TerminalReport.expectEquals(feature, 2025, profile.graduationYear)
        TerminalReport.expectEquals(feature, 2, profile.cvCount)
        TerminalReport.expectEquals(feature, true, profile.photoVisible)
        TerminalReport.expectEquals(feature, listOf("Kotlin"), profile.skillsPreview)
        TerminalReport.expectTrue(feature, transport.requests[0].url.startsWith(base + "rest/v1/profiles?"), "profiles url")
        TerminalReport.step(feature, "profile")

        val professional = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, "[" + graduate() + "]")).loadProfessional()
        )
        TerminalReport.expectEquals(feature, EmploymentStatus.SEEKING, professional.employmentStatus)
        TerminalReport.expectEquals(feature, setOf(WorkMode.HYBRID), professional.workModes)
        TerminalReport.expectEquals(feature, "Cairo", professional.location)
        TerminalReport.expectEquals(feature, "Bachelor", professional.academic.degree)
        TerminalReport.step(feature, "professional")

        val student = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, "[]")).loadProfessional()
        )
        TerminalReport.expectEquals(feature, EmploymentStatus.SEEKING, student.employmentStatus)
        TerminalReport.expectEquals(feature, "", student.location)
        TerminalReport.expectEquals(feature, emptySet<WorkMode>(), student.workModes)
        TerminalReport.expectEquals(feature, 0, student.academic.graduationYear)
        TerminalReport.step(feature, "missing graduate row has empty professional state")
    }

    @Test
    fun saveProfessionalPatchesAndKeepsOtherPreferences() = runBlocking<Unit> {
        val after = graduate("EMPLOYED", """{"work_mode":"REMOTE","work_modes":["REMOTE"],"preferred_cities":["Cairo"]}""")
        val transport = ScriptedTransport()
            .respond(200, "[" + graduate() + "]")
            .respond(200, "[$after]")
        val saved = TerminalReport.expectSuccess(
            feature,
            repo(transport).saveProfessional(EmploymentStatus.EMPLOYED, " Cairo ", setOf(WorkMode.REMOTE))
        )
        val patch = transport.requests[1]
        TerminalReport.expectEquals(feature, "PATCH", patch.method)
        TerminalReport.expectTrue(feature, patch.url.startsWith(base + "rest/v1/graduate_profiles?"), "url")
        TerminalReport.expectEquals(feature, "return=representation", patch.headers["Prefer"])
        val body = patch.body ?: ""
        TerminalReport.expectTrue(feature, body.contains("\"employment_status\":\"EMPLOYED\""), "status in $body")
        TerminalReport.expectTrue(feature, body.contains("\"location\":\"Cairo\""), "location trimmed in $body")
        TerminalReport.expectTrue(feature, body.contains("\"work_modes\":[\"REMOTE\"]"), "modes in $body")
        TerminalReport.expectTrue(feature, body.contains("\"preferred_cities\":[\"Cairo\"]"), "other keys kept in $body")
        TerminalReport.expectEquals(feature, EmploymentStatus.EMPLOYED, saved.employmentStatus)
        TerminalReport.expectEquals(feature, setOf(WorkMode.REMOTE), saved.workModes)
        TerminalReport.step(feature, "save professional")

        val keep = ScriptedTransport()
            .respond(200, "[" + graduate("FREELANCER") + "]")
            .respond(200, "[" + graduate("FREELANCER") + "]")
        TerminalReport.expectSuccess(
            feature,
            repo(keep).saveProfessional(EmploymentStatus.EMPLOYED, "Cairo", setOf(WorkMode.HYBRID))
        )
        TerminalReport.expectTrue(
            feature,
            (keep.requests[1].body ?: "").contains("\"employment_status\":\"FREELANCER\""),
            "an unchanged status keeps the stored value"
        )
        TerminalReport.step(feature, "status not flattened")

        val create = ScriptedTransport()
            .respond(200, "[]")
            .respond(201, """[{"profile_id":"$uid"}]""")
            .respond(200, "[$after]")
        TerminalReport.expectSuccess(
            feature,
            repo(create).saveProfessional(EmploymentStatus.EMPLOYED, "Cairo", setOf(WorkMode.REMOTE))
        )
        TerminalReport.expectEquals(feature, "POST", create.requests[1].method)
        TerminalReport.expectEquals(feature, base + "rest/v1/graduate_profiles", create.requests[1].url)
        TerminalReport.expectEquals(feature, """{"profile_id":"$uid"}""", create.requests[1].body)
        TerminalReport.expectEquals(feature, "PATCH", create.requests[2].method)
        TerminalReport.step(feature, "missing graduate row is created before saving")

        val denied = ScriptedTransport()
            .respond(200, "[]")
            .respond(403, """{"code":"42501","message":"permission denied"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Forbidden(AppError.GRADUATE_PROFILE_CREATE_FORBIDDEN_CODE),
            failureOf(repo(denied).saveProfessional(EmploymentStatus.EMPLOYED, "Cairo", setOf(WorkMode.REMOTE)))
        )
        TerminalReport.step(feature, "denied graduate row creation gets a clear permission error")
    }

    @Test
    fun skillsListAddUpdateDelete() = runBlocking<Unit> {
        val list = ScriptedTransport().respond(200, skillRows)
        val page = TerminalReport.expectSuccess(feature, repo(list).loadSkills(PageRequest(limit = 2)))
        TerminalReport.expectEquals(feature, 2, page.items.size)
        TerminalReport.expectEquals(feature, true, page.hasMore)
        TerminalReport.expectEquals(feature, "2", page.nextCursor)
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, page.items[0].level)
        TerminalReport.expectEquals(feature, 2, page.items[0].years)
        TerminalReport.expectEquals(feature, "Kotlin", page.items[0].name)
        TerminalReport.expectEquals(feature, SkillLevel.BEGINNER, page.items[1].level)
        TerminalReport.expectTrue(feature, list.requests[0].url.contains("limit=3"), "asks one extra row")
        TerminalReport.expectTrue(feature, list.requests[0].url.contains("offset=0"), "offset")
        TerminalReport.step(feature, "skills page")

        val add = ScriptedTransport()
            .respond(200, """[{"id":"KOTLIN","canonical_name":"Kotlin"}]""")
            .respond(201, "")
            .respond(200, skillRows)
        val all = TerminalReport.expectSuccess(feature, repo(add).addSkill("Kotlin", SkillLevel.INTERMEDIATE, 2))
        TerminalReport.expectEquals(feature, 3, all.size)
        val insert = add.requests[1]
        TerminalReport.expectEquals(feature, "POST", insert.method)
        TerminalReport.expectEquals(feature, base + "rest/v1/graduate_skills", insert.url)
        TerminalReport.expectEquals(feature, "return=minimal", insert.headers["Prefer"])
        TerminalReport.expectEquals(
            feature,
            "{\"graduate_id\":\"$uid\",\"skill_id\":\"KOTLIN\",\"level\":3,\"years_experience\":2,\"source\":\"MANUAL\"}",
            insert.body
        )
        TerminalReport.step(feature, "add skill")

        val unknown = repo(ScriptedTransport().respond(200, "[]")).addSkill("Nope", SkillLevel.BEGINNER, 1)
        TerminalReport.expectEquals(feature, AppError.Validation("skill_not_found"), failureOf(unknown))
        TerminalReport.step(feature, "skill not in the catalogue")

        val update = ScriptedTransport()
            .respond(200, """[{"skill_id":"KOTLIN"}]""")
            .respond(200, skillRows)
        TerminalReport.expectSuccess(feature, repo(update).updateSkill("KOTLIN", "Kotlin", SkillLevel.ADVANCED, 4))
        TerminalReport.expectEquals(feature, "PATCH", update.requests[0].method)
        TerminalReport.expectTrue(feature, update.requests[0].url.contains("skill_id=eq.KOTLIN"), "filter")
        TerminalReport.expectEquals(feature, "{\"level\":5,\"years_experience\":4}", update.requests[0].body)
        val missing = repo(ScriptedTransport().respond(200, "[]")).updateSkill("X", "X", SkillLevel.BEGINNER, 1)
        TerminalReport.expectEquals(feature, AppError.NotFound("skill_not_found"), failureOf(missing))
        TerminalReport.step(feature, "update skill")

        val delete = ScriptedTransport().respond(204, "").respond(200, "[]")
        val rest = TerminalReport.expectSuccess(feature, repo(delete).deleteSkill("SQL"))
        TerminalReport.expectEquals(feature, "DELETE", delete.requests[0].method)
        TerminalReport.expectTrue(feature, delete.requests[0].url.contains("skill_id=eq.SQL"), "filter")
        TerminalReport.expectEquals(feature, 0, rest.size)
        TerminalReport.step(feature, "delete skill")
    }

    @Test
    fun careerAndSetCurrentJob() = runBlocking<Unit> {
        val load = ScriptedTransport().respond(200, "[" + graduate("EMPLOYED") + "]").respond(200, careerRows)
        val career = TerminalReport.expectSuccess(feature, repo(load).loadCareer())
        TerminalReport.expectEquals(feature, "Android Developer", career.current?.title)
        TerminalReport.expectEquals(feature, 2025, career.current?.startYear)
        TerminalReport.expectEquals(feature, null, career.current?.endYear)
        TerminalReport.expectEquals(feature, 1, career.entries.size)
        TerminalReport.expectEquals(feature, 2025, career.entries[0].endYear)
        TerminalReport.expectEquals(feature, EmploymentStatus.EMPLOYED, career.employmentStatus)
        TerminalReport.step(feature, "career")

        val noCareer = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, "[]")).loadCareer()
        )
        TerminalReport.expectEquals(feature, null, noCareer.current)
        TerminalReport.expectTrue(feature, noCareer.entries.isEmpty(), "past career entries are empty")
        TerminalReport.expectEquals(feature, EmploymentStatus.SEEKING, noCareer.employmentStatus)
        TerminalReport.step(feature, "missing graduate row has empty career state")

        val set = ScriptedTransport()
            .respond(200, "[" + graduate() + "]")
            .respond(200, """{"id":"c-new","job_title":"Android Developer"}""")
            .respond(200, "[" + graduate("EMPLOYED") + "]")
            .respond(200, careerRows)
        TerminalReport.expectSuccess(feature, repo(set).setCurrentJob("Android Developer", "Nile Apps", 2026))
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/set_current_job", set.requests[1].url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_company_name\":\"Nile Apps\",\"p_job_title\":\"Android Developer\",\"p_start_date\":\"2026-01-01\"}",
            set.requests[1].body
        )
        TerminalReport.step(feature, "set current job")

        val setMissing = ScriptedTransport()
            .respond(200, "[]")
            .respond(201, """[{"profile_id":"$uid"}]""")
            .respond(200, """{"id":"c-new","job_title":"Android Developer"}""")
            .respond(200, "[" + graduate("EMPLOYED") + "]")
            .respond(200, careerRows)
        TerminalReport.expectSuccess(
            feature,
            repo(setMissing).setCurrentJob("Android Developer", "Nile Apps", 2026)
        )
        TerminalReport.expectEquals(feature, "POST", setMissing.requests[1].method)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/set_current_job", setMissing.requests[2].url)
        TerminalReport.step(feature, "current job creates a missing graduate row first")

        val early = ScriptedTransport()
            .respond(200, "[" + graduate() + "]")
            .respond(422, """{"code":"PT422","message":"START_BEFORE_PREVIOUS"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("START_BEFORE_PREVIOUS"),
            failureOf(repo(early).setCurrentJob("A", "B", 2000))
        )
        val student = ScriptedTransport()
            .respond(200, "[" + graduate() + "]")
            .respond(403, """{"code":"PT403","message":"GRADUATE_PROFILE_REQUIRED"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Forbidden("GRADUATE_PROFILE_REQUIRED"),
            failureOf(repo(student).setCurrentJob("A", "B", 2026))
        )
        TerminalReport.step(feature, "business errors keep their code")
    }

    @Test
    fun addingAPastRolePostsBothDates() = runBlocking<Unit> {
        val insert = ScriptedTransport()
            .respond(200, "[" + graduate("EMPLOYED") + "]")
            .respond(201, "")
            .respond(200, "[" + graduate("EMPLOYED") + "]")
            .respond(200, careerRows)
        TerminalReport.expectSuccess(
            feature,
            repo(insert).addPastRole("Intern", "Cairo Soft", 2023, 2025)
        )
        TerminalReport.expectTrue(
            feature,
            insert.requests[0].url.startsWith(base + "rest/v1/graduate_profiles?"),
            "graduate check runs first"
        )
        TerminalReport.expectEquals(feature, base + "rest/v1/career_history", insert.requests[1].url)
        TerminalReport.expectEquals(
            feature,
            "{\"graduate_id\":\"$uid\",\"company_name\":\"Cairo Soft\"," +
                "\"job_title\":\"Intern\",\"start_date\":\"2023-01-01\"," +
                "\"end_date\":\"2025-01-01\"}",
            insert.requests[1].body.orEmpty()
        )
        TerminalReport.step(feature, "past role inserted")

        TerminalReport.expectEquals(
            feature,
            AppError.Validation("INVALID_DATE_RANGE"),
            failureOf(repo(ScriptedTransport()).addPastRole("Intern", "Cairo Soft", 2025, 2023))
        )
        TerminalReport.step(feature, "backwards range never reaches the network")
    }
}
