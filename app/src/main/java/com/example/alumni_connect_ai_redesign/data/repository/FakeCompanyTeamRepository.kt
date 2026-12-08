package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyTeamDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.TeamMemberDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyTeam
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyTeamRepository
import kotlinx.coroutines.delay

/**
 * حالات الفريق: [DEFAULT] المستخدم مالك (إطار ٤٣)، [RECRUITER] و[VIEWER] للقراءة فقط
 * (إطار ٤٤)، [ERROR] فشل شبكة.
 */
enum class CompanyTeamScenario { DEFAULT, RECRUITER, VIEWER, ERROR }

/**
 * تنفيذ مؤقت للفريق: سارة (مالك)، أحمد (مسؤول توظيف)، منى (مشاهد). الإضافة
 * بمعرّف UUID بس؛ المعرّف المعروف كـ"غير موجود" بيرجّع NotFound، والمكرر Conflict.
 */
class FakeCompanyTeamRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: CompanyTeamScenario = CompanyTeamScenario.DEFAULT
) : CompanyTeamRepository {

    private val members: MutableList<TeamMemberDto> = mutableListOf(
        TeamMemberDto("11111111-1111-4111-8111-111111111111", "سارة", "س", "sara@example.com", "owner"),
        TeamMemberDto("22222222-2222-4222-8222-222222222222", "أحمد", "أ", "ahmed@example.com", "recruiter"),
        TeamMemberDto("33333333-3333-4333-8333-333333333333", "منى", "م", "mona@example.com", "viewer")
    )

    private val myRole: String = when (scenario) {
        CompanyTeamScenario.RECRUITER -> "recruiter"
        CompanyTeamScenario.VIEWER -> "viewer"
        else -> "owner"
    }

    override suspend fun loadTeam(): AppResult<CompanyTeam> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        snapshot()
    }

    override suspend fun addMember(draft: NewMemberDraft): AppResult<CompanyTeam> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            if (myRole != "owner") throw TransportFailure(TransportError.Forbidden("owner_only"))
            if (draft.role !in NewMemberDraft.AssignableRoles) {
                throw TransportFailure(TransportError.Validation("role"))
            }
            val id = draft.userId.trim().lowercase()
            if (id == UNKNOWN_USER_ID) throw TransportFailure(TransportError.NotFound("user"))
            if (members.any { it.user_id == id }) {
                throw TransportFailure(TransportError.Conflict("already_member"))
            }
            members += TeamMemberDto(
                user_id = id,
                name = "عضو جديد",
                initial = "ع",
                email = "member-${members.size + 1}@example.com",
                role = CompanyMapper.fromRole(draft.role)
            )
            snapshot()
        }

    private fun snapshot(): CompanyTeam =
        CompanyMapper.toDomain(CompanyTeamDto(members = members.toList(), my_role = myRole))

    private fun failIfScenarioError() {
        if (scenario == CompanyTeamScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
    }

    companion object {
        /** معرّف الاختبار لمستخدم مش موجود على المنصة. */
        const val UNKNOWN_USER_ID = "00000000-0000-4000-8000-000000000000"
    }
}
