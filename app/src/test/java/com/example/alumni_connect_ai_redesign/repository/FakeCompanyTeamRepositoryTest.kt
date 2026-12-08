package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.CompanyTeamScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyTeamRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الفريق: إضافة بمعرّف للمالك فقط (إطارات ٤٣ و٤٤). */
class FakeCompanyTeamRepositoryTest {

    private val feature = "CompanyTeam"
    private val newId = "123e4567-e89b-42d3-a456-426614174000"

    private fun repo(scenario: CompanyTeamScenario = CompanyTeamScenario.DEFAULT) =
        FakeCompanyTeamRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun ownerSeesThreeMembersAndCanManage() = runBlocking<Unit> {
        val team = ok(feature, "loadTeam") { repo().loadTeam() }
        TerminalReport.expectEquals(feature, 3, team.members.size)
        TerminalReport.expectTrue(feature, team.canManage, "owner manages")
    }

    @Test
    fun viewerAndRecruiterCannotManageOrAdd() = runBlocking<Unit> {
        listOf(CompanyTeamScenario.VIEWER, CompanyTeamScenario.RECRUITER).forEach { scenario ->
            val repo = repo(scenario)
            TerminalReport.expectTrue(feature, !ok(feature, "loadTeam $scenario") { repo.loadTeam() }.canManage, "read-only")
            failed(feature, "addMember $scenario") { repo.addMember(NewMemberDraft(userId = newId)) }
        }
    }

    @Test
    fun addingByUuidReturnsTheLongerTeam() = runBlocking<Unit> {
        val repo = repo()
        val team = ok(feature, "addMember") { repo.addMember(NewMemberDraft(userId = newId, role = CompanyRole.VIEWER)) }
        TerminalReport.expectEquals(feature, 4, team.members.size)
        TerminalReport.expectEquals(feature, CompanyRole.VIEWER, team.members.last().role)
        failed(feature, "addMember duplicate") { repo.addMember(NewMemberDraft(userId = newId)) }
    }

    @Test
    fun unknownUserAndOwnerRoleAreRejected() = runBlocking<Unit> {
        val repo = repo()
        failed(feature, "unknown user") { repo.addMember(NewMemberDraft(userId = FakeCompanyTeamRepository.UNKNOWN_USER_ID)) }
        failed(feature, "owner role") { repo.addMember(NewMemberDraft(userId = newId, role = CompanyRole.OWNER)) }
    }

    @Test
    fun errorScenarioFails() = runBlocking<Unit> {
        failed(feature, "loadTeam ERROR") { repo(CompanyTeamScenario.ERROR).loadTeam() }
    }
}
