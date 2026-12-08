package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ApplicantMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantDetailDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantEventDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantSummaryDto
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantDetail
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantSummary
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository

/**
 * متقدمو الشركة من Supabase (٤٨-٥٠).
 *
 * - القراءة من `applications` محصورة بفرص الشركة (`opportunity_id in (...)`)، لأن سياسة
 *   `applications` بترجّع للمستخدم طلباته الشخصية كخريج كمان.
 * - "متقدم N" رقم تسلسلي محلي (ترتيب `applied_at` تنازلي) لأن الجدول مفيهوش عمود رقم.
 * - السيرة (`cv`) مش بتوصل: سياسة `cv_documents` بتسمح لصاحب المستند نفسه بس.
 * - الانتقالات المسموحة بتتحسب هنا زي الـFake؛ القرار نفسه بـ`update_application_status`.
 */
class RealApplicantRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ApplicantRepository {

    private val context = CompanyContext(gateway, currentUserId)

    override suspend fun loadApplicants(
        filter: ApplicantFilter,
        page: PageRequest
    ): AppResult<Page<ApplicantSummary>> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val opportunityIds = when (val result = companyOpportunityIds(snapshot.companyId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (opportunityIds.isEmpty()) {
            return AppResult.Success(Page<ApplicantSummary>(items = emptyList()))
        }
        val offset = page.cursor?.toIntOrNull() ?: 0
        if (offset < 0) return AppResult.Failure(AppError.Validation(CURSOR_CODE))
        val query = linkedMapOf(
            "select" to APPLICANT_SELECT,
            "order" to "applied_at.desc",
            "limit" to (page.limit + 1).toString(),
            "offset" to offset.toString(),
            "opportunity_id" to "in.(" + opportunityIds.joinToString(",") + ")"
        )
        statusFilter(filter)?.let { query["status"] = it }
        val rows = when (val result = gateway.rows(APPLICATIONS_PATH, query)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val pageRows = rows.take(page.limit)
        val now = clock()
        val items = ArrayList<ApplicantSummary>(pageRows.size)
        pageRows.forEachIndexed { index, row ->
            val id = AppRows.text(row, "id")
                ?: return AppResult.Failure(AppError.MalformedResponse)
            val applied = AppRows.millis(row, "applied_at")
                ?: return AppResult.Failure(AppError.MalformedResponse)
            val status = applicantStatus(AppRows.text(row, "status"))
                ?: return AppResult.Failure(AppError.MalformedResponse)
            items += ApplicantMapper.toDomain(
                ApplicantSummaryDto(
                    id = id,
                    number = offset + index + 1,
                    opportunity_title = opportunityTitle(row),
                    applied_at = Iso8601.format(applied),
                    status = status
                ),
                now
            )
        }
        val hasMore = rows.size > page.limit
        return AppResult.Success(
            Page(
                items = items,
                hasMore = hasMore,
                nextCursor = if (hasMore) (offset + page.limit).toString() else null
            )
        )
    }

    override suspend fun loadApplicant(applicantId: String): AppResult<ApplicantDetail> {
        val snapshot = when (val result = context.load()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (!AppRows.isUuid(applicantId)) return notFound()
        val opportunityIds = when (val result = companyOpportunityIds(snapshot.companyId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (opportunityIds.isEmpty()) return notFound()
        val rows = when (
            val result = gateway.rows(
                APPLICATIONS_PATH,
                mapOf(
                    "select" to APPLICANT_SELECT + ",status_source",
                    "id" to "eq." + applicantId,
                    "opportunity_id" to "in.(" + opportunityIds.joinToString(",") + ")",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound()
        val applied = AppRows.millis(row, "applied_at")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val backendStatus = AppRows.text(row, "status")
        val status = applicantStatus(backendStatus)
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val number = when (val result = ordinal(applicantId, opportunityIds)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val history = when (val result = historyEvents(applicantId, applied)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val canDecide = canDecide(
            role = snapshot.role,
            backendStatus = backendStatus,
            statusSource = AppRows.text(row, "status_source")
        )
        val detail = ApplicantDetailDto(
            id = applicantId,
            number = number,
            opportunity_title = opportunityTitle(row),
            applied_at = Iso8601.format(applied),
            status = status,
            cv = null,
            history = history,
            allowed_next = allowedNext(status, canDecide),
            can_decide = canDecide
        )
        return AppResult.Success(ApplicantMapper.toDomain(detail, clock()))
    }

    override suspend fun decide(
        applicantId: String,
        status: ApplicantStatus
    ): AppResult<ApplicantDetail> {
        if (!AppRows.isUuid(applicantId)) return notFound()
        val backend = backendStatus(status)
            ?: return AppResult.Failure(AppError.Validation(STATUS_CODE))
        val updated = gateway.rpcRow(
            "update_application_status",
            mapOf("p_application_id" to applicantId, "p_status" to backend)
        )
        if (updated is AppResult.Failure) return updated
        return loadApplicant(applicantId)
    }

    /**
     * فرص الشركة: بنحصر بيها الطلبات، لأن سياسة `applications` بترجّع للمستخدم
     * طلباته الشخصية كخريج كمان مش طلبات شركته بس.
     */
    private suspend fun companyOpportunityIds(companyId: String): AppResult<List<String>> {
        val rows = when (
            val result = gateway.rows(
                OPPORTUNITIES_PATH,
                mapOf("select" to "id", "company_id" to "eq." + companyId)
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(rows.mapNotNull { AppRows.text(it, "id") })
    }

    /** رقم المتقدم = ترتيبه في طلبات الشركة مرتبة بالأحدث. */
    private suspend fun ordinal(
        applicantId: String,
        opportunityIds: List<String>
    ): AppResult<Int> {
        if (opportunityIds.isEmpty()) return notFound()
        val rows = when (
            val result = gateway.rows(
                APPLICATIONS_PATH,
                mapOf(
                    "select" to "id",
                    "order" to "applied_at.desc",
                    "opportunity_id" to "in.(" + opportunityIds.joinToString(",") + ")"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val index = rows.indexOfFirst { AppRows.text(it, "id") == applicantId }
        if (index < 0) return notFound()
        return AppResult.Success(index + 1)
    }

    /** الأحدث الأول، وحدث "تم الإرسال" (status = null) آخر القايمة زي الـFake. */
    private suspend fun historyEvents(
        applicationId: String,
        appliedMillis: Long
    ): AppResult<List<ApplicantEventDto>> {
        val rows = when (
            val result = gateway.rows(
                HISTORY_PATH,
                mapOf(
                    "select" to "new_status,changed_at",
                    "application_id" to "eq." + applicationId,
                    "order" to "changed_at.desc"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val events = ArrayList<ApplicantEventDto>(rows.size + 1)
        rows.forEach { row ->
            val status = applicantStatus(AppRows.text(row, "new_status"))
            val at = AppRows.millis(row, "changed_at")
            if (status != null && at != null) {
                events += ApplicantEventDto(status = status, at = Iso8601.format(at))
            }
        }
        events += ApplicantEventDto(status = null, at = Iso8601.format(appliedMillis))
        return AppResult.Success(events)
    }

    private fun opportunityTitle(row: Map<String, Any?>): String =
        AppRows.text(AppRows.child(row, "opportunities"), "title").orEmpty()

    private fun canDecide(
        role: String,
        backendStatus: String?,
        statusSource: String?
    ): Boolean {
        if (role != ROLE_OWNER && role != ROLE_RECRUITER) return false
        if (statusSource == SOURCE_SEED_SAMPLE) return false
        return backendStatus != null && backendStatus !in FINAL_STATUSES
    }

    private fun allowedNext(status: String, canDecide: Boolean): List<String> {
        if (!canDecide) return emptyList()
        return when (status) {
            "new" -> listOf("review", "rejected")
            "review" -> listOf("shortlisted", "interview", "rejected")
            "shortlisted" -> listOf("interview", "accepted", "rejected")
            "interview" -> listOf("accepted", "rejected")
            else -> emptyList()
        }
    }

    private fun notFound(): AppResult.Failure =
        AppResult.Failure(AppError.NotFound(APPLICANT_NOT_FOUND_CODE))

    private companion object {
        const val APPLICATIONS_PATH = "rest/v1/applications"
        const val HISTORY_PATH = "rest/v1/application_status_history"
        const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        const val APPLICANT_SELECT =
            "id,status,applied_at,opportunities(title)"
        const val APPLICANT_NOT_FOUND_CODE = "applicant_not_found"
        const val CURSOR_CODE = "cursor"
        const val STATUS_CODE = "status"
        const val ROLE_OWNER = "owner"
        const val ROLE_RECRUITER = "recruiter"
        const val SOURCE_SEED_SAMPLE = "SEED_SAMPLE"

        val FINAL_STATUSES = setOf("ACCEPTED", "REJECTED", "WITHDRAWN")

        /** فلتر الشاشة → شرط PostgREST. "الكل" بيستثني المسحوب بس. */
        fun statusFilter(filter: ApplicantFilter): String? = when (filter) {
            ApplicantFilter.ALL -> "neq.WITHDRAWN"
            ApplicantFilter.NEW -> "eq.SUBMITTED"
            ApplicantFilter.REVIEW -> "eq.UNDER_REVIEW"
            ApplicantFilter.INTERVIEW -> "eq.INTERVIEW"
        }

        /** أكواد الباك إند (UPPER) → أكواد العقد اللي ApplicantMapper بيقراها. */
        fun applicantStatus(value: String?): String? = when (value) {
            "SUBMITTED" -> "new"
            "UNDER_REVIEW" -> "review"
            "SHORTLISTED" -> "shortlisted"
            "INTERVIEW" -> "interview"
            "ACCEPTED" -> "accepted"
            "REJECTED" -> "rejected"
            else -> null
        }

        /** أكواد العقد → أكواد الباك إند؛ "جديد" مش قرار فبيرجع null. */
        fun backendStatus(status: ApplicantStatus): String? = when (status) {
            ApplicantStatus.NEW -> null
            ApplicantStatus.REVIEW -> "UNDER_REVIEW"
            ApplicantStatus.SHORTLISTED -> "SHORTLISTED"
            ApplicantStatus.INTERVIEW -> "INTERVIEW"
            ApplicantStatus.ACCEPTED -> "ACCEPTED"
            ApplicantStatus.REJECTED -> "REJECTED"
        }
    }
}
