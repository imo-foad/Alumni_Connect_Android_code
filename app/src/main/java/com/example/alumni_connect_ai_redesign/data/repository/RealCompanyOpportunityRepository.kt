package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyOpportunityDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft
import com.example.alumni_connect_ai_redesign.domain.model.DeadlineText
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository

/**
 * فرص الشركة من Supabase (٤٥-٤٧).
 *
 * - القراءة من `opportunities` بفلتر `company_id` (الـRLS بتسمح للعضو بشركته بس).
 * - الإنشاء بـ`create_company_job` للوظائف و`create_company_internship` للتدريب،
 *   والاتنين بيبدأوا `DRAFT`؛ النشر بـ`publish_company_job` وبعد توثيق الشركة بس.
 * - التعديل بـ`update_company_job`، والإغلاق بـ`close_company_job`.
 * - `requires_cv` مش بيتخزن: الـRPC مش بياخده ومفيش grant تحديث على الجدول
 *   (باك إند ناقص)، فالحقل في النموذج مش بيتأثر.
 * - فرص "برنامج" مالهاش RPC من الشركة، فبترجع "غير متاح" بدل ما نخترع جدول.
 */
class RealCompanyOpportunityRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CompanyOpportunityRepository {

    private val context = CompanyContext(gateway, currentUserId)

    override suspend fun loadOpportunities(): AppResult<List<CompanyOpportunity>> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val rows = when (
            val result = gateway.rows(
                OPPORTUNITIES_PATH,
                mapOf(
                    "select" to OPPORTUNITY_SELECT,
                    "company_id" to "eq." + snapshot.companyId,
                    "order" to "created_at.desc"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val ids = rows.mapNotNull { AppRows.text(it, "id") }
        val counts = when (val result = applicantCounts(ids)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val opportunities = ArrayList<CompanyOpportunity>(rows.size)
        rows.forEach { row ->
            val dto = opportunityDto(row, counts)
                ?: return AppResult.Failure(AppError.MalformedResponse)
            opportunities += CompanyMapper.toDomain(dto)
        }
        return AppResult.Success(opportunities)
    }

    override suspend fun loadOpportunity(opportunityId: String): AppResult<CompanyOpportunity> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (!AppRows.isUuid(opportunityId)) return notFound()
        val rows = when (
            val result = gateway.rows(
                OPPORTUNITIES_PATH,
                mapOf(
                    "select" to OPPORTUNITY_SELECT,
                    "id" to "eq." + opportunityId,
                    "company_id" to "eq." + snapshot.companyId,
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound()
        val counts = when (val result = applicantCounts(listOf(opportunityId))) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val dto = opportunityDto(row, counts)
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(CompanyMapper.toDomain(dto))
    }

    override suspend fun createOpportunity(
        draft: CompanyOpportunityDraft,
        publish: Boolean
    ): AppResult<CompanyOpportunity> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val body = linkedMapOf<String, Any?>(
            "p_company_id" to snapshot.companyId,
            "p_title" to draft.title.trim(),
            "p_description" to draft.description.trim(),
            "p_attendance_mode" to ATTENDANCE_MODE,
            "p_experience_level" to EXPERIENCE_LEVEL
        )
        DeadlineText.parse(draft.deadlineText)?.let { body["p_deadline"] = Iso8601.format(it) }
        val created = when (draft.kind) {
            OpportunityKind.JOB -> {
                body["p_employment_type"] = EMPLOYMENT_TYPE
                gateway.rpcRow("create_company_job", body)
            }

            OpportunityKind.INTERNSHIP -> gateway.rpcRow("create_company_internship", body)

            // مفيش RPC لفرص "برنامج" من الشركة على الباك إند.
            OpportunityKind.PROGRAM -> return unavailable()
        }
        val row = when (created) {
            is AppResult.Failure -> return created
            is AppResult.Success -> created.value
        }
        val id = AppRows.text(row, "id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        if (publish) {
            when (val published = gateway.rpcRow("publish_company_job", mapOf("p_opportunity_id" to id))) {
                is AppResult.Failure -> return published
                is AppResult.Success -> Unit
            }
        }
        return loadOpportunity(id)
    }

    override suspend fun updateOpportunity(
        opportunityId: String,
        draft: CompanyOpportunityDraft
    ): AppResult<CompanyOpportunity> {
        when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> Unit
        }
        if (!AppRows.isUuid(opportunityId)) return notFound()
        val body = linkedMapOf<String, Any?>(
            "p_opportunity_id" to opportunityId,
            "p_title" to draft.title.trim(),
            "p_description" to draft.description.trim(),
            "p_attendance_mode" to ATTENDANCE_MODE
        )
        DeadlineText.parse(draft.deadlineText)?.let { body["p_deadline"] = Iso8601.format(it) }
        val updated = gateway.rpcRow("update_company_job", body)
        if (updated is AppResult.Failure) return updated
        return loadOpportunity(opportunityId)
    }

    override suspend fun publishOpportunity(opportunityId: String): AppResult<CompanyOpportunity> {
        when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> Unit
        }
        if (!AppRows.isUuid(opportunityId)) return notFound()
        val published = gateway.rpcRow("publish_company_job", mapOf("p_opportunity_id" to opportunityId))
        if (published is AppResult.Failure) return published
        return loadOpportunity(opportunityId)
    }

    override suspend fun closeOpportunity(opportunityId: String): AppResult<CompanyOpportunity> {
        when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> Unit
        }
        if (!AppRows.isUuid(opportunityId)) return notFound()
        val closed = gateway.rpcRow("close_company_job", mapOf("p_opportunity_id" to opportunityId))
        if (closed is AppResult.Failure) return closed
        return loadOpportunity(opportunityId)
    }

    private fun opportunityDto(
        row: Map<String, Any?>,
        counts: Map<String, Int>
    ): CompanyOpportunityDto? {
        val id = AppRows.text(row, "id") ?: return null
        val kind = kindCode(AppRows.text(row, "type")) ?: return null
        val status = statusCode(AppRows.text(row, "status")) ?: return null
        return CompanyOpportunityDto(
            id = id,
            title = AppRows.text(row, "title").orEmpty(),
            kind = kind,
            status = status,
            description = AppRows.text(row, "description").orEmpty(),
            deadline = AppRows.millis(row, "deadline")?.let { Iso8601.format(it) },
            requires_cv = AppRows.flag(row, "requires_cv") ?: false,
            applicant_count = counts[id] ?: 0
        )
    }

    private suspend fun applicantCounts(
        opportunityIds: List<String>
    ): AppResult<Map<String, Int>> {
        if (opportunityIds.isEmpty()) return AppResult.Success(emptyMap())
        val rows = when (
            val result = gateway.rows(
                APPLICATIONS_PATH,
                mapOf(
                    "select" to "opportunity_id",
                    "opportunity_id" to "in.(" + opportunityIds.joinToString(",") + ")"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val counts = HashMap<String, Int>()
        rows.forEach { row ->
            val id = AppRows.text(row, "opportunity_id") ?: return@forEach
            counts[id] = (counts[id] ?: 0) + 1
        }
        return AppResult.Success(counts)
    }

    private fun notFound(): AppResult.Failure =
        AppResult.Failure(AppError.NotFound(OPPORTUNITY_NOT_FOUND_CODE))

    private fun unavailable(): AppResult.Failure =
        AppResult.Failure(AppError.Validation(AppError.Validation.CODE_FEATURE_UNAVAILABLE))

    private companion object {
        const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        const val APPLICATIONS_PATH = "rest/v1/applications"
        const val OPPORTUNITY_SELECT =
            "id,title,type,status,description,deadline,requires_cv,created_at"
        const val OPPORTUNITY_NOT_FOUND_CODE = "opportunity_not_found"
        const val ATTENDANCE_MODE = "ONSITE"
        const val EMPLOYMENT_TYPE = "FULL_TIME"
        const val EXPERIENCE_LEVEL = "FRESH_GRADUATE"

        /** أكواد الباك إند (UPPER) → أكواد العقد اللي CompanyMapper بيقراها. */
        fun kindCode(value: String?): String? = when (value) {
            "JOB" -> "job"
            "INTERNSHIP" -> "internship"
            "PROGRAM" -> "program"
            else -> null
        }

        fun statusCode(value: String?): String? = when (value) {
            "DRAFT" -> "draft"
            "ACTIVE" -> "published"
            "CLOSED", "EXPIRED", "CANCELLED" -> "closed"
            else -> null
        }
    }
}
