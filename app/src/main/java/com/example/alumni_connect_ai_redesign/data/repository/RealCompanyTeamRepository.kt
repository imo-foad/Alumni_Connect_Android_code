package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyTeamDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.TeamMemberDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyTeam
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyTeamRepository

/**
 * فريق الشركة من Supabase (٤٣ و٤٤).
 *
 * - الأعضاء من `company_memberships` النشطة، والدور جاي من السيرفر مش من الواجهة.
 * - الإضافة بـ`set_company_member` (للمالك بس على الباك إند كمان).
 * - الاسم والإيميل مش بيوصلوا: سياسة `profiles` بتسمح بقراءة صف المستخدم نفسه بس،
 *   ومفيش RPC بيرجّع أعضاء الشركة بأسمائهم، فبنسيبهم فاضيين بدل ما نخترع بيانات.
 */
class RealCompanyTeamRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CompanyTeamRepository {

    private val context = CompanyContext(gateway, currentUserId)

    override suspend fun loadTeam(): AppResult<CompanyTeam> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val rows = when (
            val result = gateway.rows(
                MEMBERSHIPS_PATH,
                mapOf(
                    "select" to "user_id,role",
                    "company_id" to "eq." + snapshot.companyId,
                    "is_active" to "eq.true",
                    "order" to "created_at.asc"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val members = ArrayList<TeamMemberDto>(rows.size)
        rows.forEach { row ->
            val userId = AppRows.text(row, "user_id") ?: return@forEach
            members += TeamMemberDto(
                user_id = userId,
                name = "",
                initial = UNKNOWN_INITIAL,
                email = "",
                role = CompanyContext.roleCode(AppRows.text(row, "role"))
            )
        }
        return AppResult.Success(
            CompanyMapper.toDomain(CompanyTeamDto(members = members, my_role = snapshot.role))
        )
    }

    override suspend fun addMember(draft: NewMemberDraft): AppResult<CompanyTeam> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (snapshot.role != OWNER_ROLE) {
            return AppResult.Failure(AppError.Forbidden(OWNER_ONLY_CODE))
        }
        if (draft.role !in NewMemberDraft.AssignableRoles) {
            return AppResult.Failure(AppError.Validation(ROLE_CODE))
        }
        val userId = draft.userId.trim().lowercase()
        if (!AppRows.isUuid(userId)) return AppResult.Failure(AppError.Validation(USER_ID_CODE))
        val body = linkedMapOf<String, Any?>(
            "p_company_id" to snapshot.companyId,
            "p_user_id" to userId,
            "p_role" to CompanyContext.backendRole(CompanyMapper.fromRole(draft.role)),
            "p_is_active" to true
        )
        val added = gateway.rpcRow("set_company_member", body)
        if (added is AppResult.Failure) return added
        return loadTeam()
    }

    private companion object {
        const val MEMBERSHIPS_PATH = "rest/v1/company_memberships"
        const val OWNER_ROLE = "owner"
        const val OWNER_ONLY_CODE = "owner_only"
        const val ROLE_CODE = "role"
        const val USER_ID_CODE = "member_user_id"

        /** نفس حرف الـinitial اللي [AppRows.initial] بيرجّعه للاسم الفاضي. */
        const val UNKNOWN_INITIAL = "؟"
    }
}
