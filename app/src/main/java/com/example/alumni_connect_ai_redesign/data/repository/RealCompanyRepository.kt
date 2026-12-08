package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyAccessDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyDashboardDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyStatsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.VerificationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDashboard
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyProfile
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository

/**
 * الشركة من Supabase (٣٩-٤٢).
 *
 * - الشركة = أول عضوية نشطة للمستخدم ([CompanyContext])، ومفيش شركة = NotFound.
 * - الإحصاءات قراءات مباشرة من `opportunities` و`company_memberships` و`applications`
 *   (مفيش RPC للإحصاءات، والـRLS بتسمح للعضو بقراءة شركته بس).
 * - سجل التوثيق من `company_verification_history`، وحدث "created" من `companies.created_at`.
 * - `sector` و`city` مش أعمدة في `companies`، فبيرجعوا فاضيين.
 * - الإنشاء بـ`create_company`، والشركة الجديدة بتبدأ `PENDING_REVIEW` من غير توثيق تلقائي.
 */
class RealCompanyRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CompanyRepository, CompanyAccessRepository {

    private val context = CompanyContext(gateway, currentUserId)

    override suspend fun loadDashboard(): AppResult<CompanyDashboard> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val opportunities = when (val result = opportunityRows(snapshot.companyId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val team = when (val result = teamSize(snapshot.companyId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val opportunityIds = opportunities.mapNotNull { AppRows.text(it, "id") }
        val newApplicants = when (val result = newApplicantCount(opportunityIds)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val profile = when (val result = profile(snapshot)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(
            CompanyMapper.toDomain(
                CompanyDashboardDto(
                    profile = profile,
                    stats = CompanyStatsDto(
                        published_count = opportunities.count { AppRows.text(it, "status") == "ACTIVE" },
                        draft_count = opportunities.count { AppRows.text(it, "status") == "DRAFT" },
                        team_count = team,
                        new_applicants = newApplicants
                    )
                )
            )
        )
    }

    override suspend fun loadProfile(): AppResult<CompanyProfile> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val profile = when (val result = profile(snapshot)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(CompanyMapper.toDomain(profile))
    }

    override suspend fun loadAccess(): AppResult<CompanyAccess> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(
            CompanyMapper.toDomain(
                CompanyAccessDto(verification = snapshot.verification, role = snapshot.role)
            )
        )
    }

    override suspend fun createCompany(draft: CompanyDraft): AppResult<CompanyProfile> {
        val body = linkedMapOf<String, Any?>("p_name" to draft.name.trim())
        draft.website.trim().takeIf { it.isNotEmpty() }?.let { body["p_website"] = it }
        draft.description.trim().takeIf { it.isNotEmpty() }?.let { body["p_description"] = it }
        val created = gateway.rpcRow("create_company", body)
        if (created is AppResult.Failure) return created
        return loadProfile()
    }

    private suspend fun profile(
        snapshot: CompanyContext.Snapshot
    ): AppResult<CompanyProfileDto> {
        val history = when (val result = verificationHistory(snapshot)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(
            CompanyProfileDto(
                id = snapshot.companyId,
                name = snapshot.name,
                initial = AppRows.initial(snapshot.name),
                sector = "",
                city = "",
                website = snapshot.website,
                description = snapshot.description,
                verification = snapshot.verification,
                role = snapshot.role,
                history = history
            )
        )
    }

    /** الأحدث الأول، وحدث "created" آخر القايمة زي الـFake. */
    private suspend fun verificationHistory(
        snapshot: CompanyContext.Snapshot
    ): AppResult<List<VerificationEventDto>> {
        val rows = when (
            val result = gateway.rows(
                HISTORY_PATH,
                mapOf(
                    "select" to "new_status,changed_at",
                    "company_id" to "eq." + snapshot.companyId,
                    "order" to "changed_at.desc"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val events = ArrayList<VerificationEventDto>(rows.size + 1)
        rows.forEach { row ->
            val kind = when (AppRows.text(row, "new_status")) {
                "VERIFIED" -> "verified"
                "REJECTED" -> "rejected"
                "SUSPENDED" -> "suspended"
                else -> null
            }
            val at = AppRows.millis(row, "changed_at")
            if (kind != null && at != null) {
                events += VerificationEventDto(kind = kind, at = Iso8601.format(at))
            }
        }
        snapshot.createdMillis?.let {
            events += VerificationEventDto(kind = "created", at = Iso8601.format(it))
        }
        return AppResult.Success(events)
    }

    private suspend fun opportunityRows(companyId: String): AppResult<List<Map<String, Any?>>> =
        gateway.rows(
            OPPORTUNITIES_PATH,
            mapOf("select" to "id,status", "company_id" to "eq." + companyId)
        )

    private suspend fun teamSize(companyId: String): AppResult<Int> {
        val rows = when (
            val result = gateway.rows(
                MEMBERSHIPS_PATH,
                mapOf(
                    "select" to "user_id",
                    "company_id" to "eq." + companyId,
                    "is_active" to "eq.true"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(rows.size)
    }

    private suspend fun newApplicantCount(opportunityIds: List<String>): AppResult<Int> {
        if (opportunityIds.isEmpty()) return AppResult.Success(0)
        val rows = when (
            val result = gateway.rows(
                APPLICATIONS_PATH,
                mapOf(
                    "select" to "id",
                    "status" to "eq.SUBMITTED",
                    "opportunity_id" to "in.(" + opportunityIds.joinToString(",") + ")"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(rows.size)
    }

    private companion object {
        const val MEMBERSHIPS_PATH = "rest/v1/company_memberships"
        const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        const val APPLICATIONS_PATH = "rest/v1/applications"
        const val HISTORY_PATH = "rest/v1/company_verification_history"
    }
}
