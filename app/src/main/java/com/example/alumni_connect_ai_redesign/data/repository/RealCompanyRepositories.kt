package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ApplicantMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.domain.repository.*
import java.util.Locale

/**
 * مستودعات الشركة الحقيقية. كل صلاحية شركة تُشتق من العضوية النشطة للمستخدم الحالي،
 * ولا يُقبل company_id من الواجهة كمصدر للصلاحية.
 */
class RealCompanyRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CompanyRepository, CompanyAccessRepository {

    override suspend fun loadDashboard(): AppResult<CompanyDashboard> {
        val context = when (val r = companyContext()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val profile = when (val r = profile(context)) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val opportunities = when (val r = gateway.rows(
            "rest/v1/opportunities",
            mapOf("select" to "id,status", "company_id" to "eq.${context.companyId}", "limit" to "500")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val members = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "user_id", "company_id" to "eq.${context.companyId}", "is_active" to "eq.true", "limit" to "500")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val ownedOpportunityIds = opportunities.mapNotNull { AppRows.text(it, "id") }.toSet()
        val scopedNew = if (ownedOpportunityIds.isEmpty()) 0 else {
            val apps = when (val r = gateway.rows(
                "rest/v1/applications",
                mapOf("select" to "id,opportunity_id,status", "opportunity_id" to "in.(${ownedOpportunityIds.joinToString(",")})", "status" to "eq.SUBMITTED", "limit" to "500")
            )) {
                is AppResult.Failure -> return r
                is AppResult.Success -> r.value
            }
            apps.size
        }
        val stats = CompanyStats(
            publishedCount = opportunities.count { AppRows.text(it, "status") == "ACTIVE" },
            draftCount = opportunities.count { AppRows.text(it, "status") == "DRAFT" },
            teamCount = members.size,
            newApplicants = scopedNew
        )
        return AppResult.Success(CompanyDashboard(profile, stats))
    }

    override suspend fun loadProfile(): AppResult<CompanyProfile> {
        val context = when (val r = companyContext()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        return profile(context)
    }

    override suspend fun loadAccess(): AppResult<CompanyAccess> {
        val context = when (val r = companyContext()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        return AppResult.Success(CompanyAccess(CompanyMapper.verification(context.verification), CompanyMapper.role(context.role)))
    }

    override suspend fun createCompany(draft: CompanyDraft): AppResult<CompanyProfile> {
        val existing = companyContext()
        if (existing is AppResult.Success) {
            return AppResult.Failure(AppError.Conflict("company_exists"))
        }
        if (existing is AppResult.Failure && existing.error !is AppError.NotFound) return existing
        val created = gateway.rpcRow(
            "create_company",
            mapOf(
                "p_name" to draft.name.trim(),
                "p_website" to draft.website.trim().takeIf { it.isNotBlank() && it != "https://" },
                "p_description" to draft.description.trim().takeIf { it.isNotBlank() }
            )
        )
        if (created is AppResult.Failure) return created
        return loadProfile()
    }

    private suspend fun profile(context: CompanyContext): AppResult<CompanyProfile> {
        val rows = when (val r = gateway.rows(
            "rest/v1/companies",
            mapOf("select" to "id,name,website,description,verification_status,created_at", "id" to "eq.${context.companyId}", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val row = rows.firstOrNull() ?: return AppResult.Failure(AppError.NotFound("company"))
        val historyRows = when (val r = gateway.rows(
            "rest/v1/company_verification_history",
            mapOf("select" to "new_status,changed_at", "company_id" to "eq.${context.companyId}", "order" to "changed_at.desc", "limit" to "50")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val name = AppRows.text(row, "name") ?: return malformed()
        val verification = AppRows.text(row, "verification_status") ?: return malformed()
        val createdAt = AppRows.text(row, "created_at") ?: return malformed()
        val events = buildList {
            add(VerificationEvent(VerificationEventKind.CREATED, Iso8601.parseMillis(createdAt)))
            historyRows.forEach { event ->
                val kind = when (AppRows.text(event, "new_status")) {
                    "VERIFIED" -> VerificationEventKind.VERIFIED
                    "REJECTED" -> VerificationEventKind.REJECTED
                    "SUSPENDED" -> VerificationEventKind.SUSPENDED
                    "PENDING_REVIEW" -> VerificationEventKind.CREATED
                    else -> return malformed()
                }
                val at = AppRows.text(event, "changed_at") ?: return malformed()
                add(VerificationEvent(kind, Iso8601.parseMillis(at)))
            }
        }
        return AppResult.Success(
            CompanyProfile(
                id = context.companyId,
                name = name,
                initial = AppRows.initial(name),
                sector = "",
                city = "",
                website = AppRows.text(row, "website"),
                description = AppRows.text(row, "description").orEmpty(),
                verification = CompanyMapper.verification(verification.lowercase(Locale.ROOT).replace("pending_review", "pending_review")),
                role = CompanyMapper.role(context.role.lowercase(Locale.ROOT)),
                history = events
            )
        )
    }

    private suspend fun companyContext(): AppResult<CompanyContext> {
        val uid = currentUserId()?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "company_id,role", "user_id" to "eq.$uid", "is_active" to "eq.true", "order" to "created_at.asc", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val membership = rows.firstOrNull() ?: return AppResult.Failure(AppError.NotFound("company"))
        val companyId = AppRows.text(membership, "company_id") ?: return malformed()
        val role = AppRows.text(membership, "role") ?: return malformed()
        val company = when (val r = gateway.rows(
            "rest/v1/companies",
            mapOf("select" to "verification_status", "id" to "eq.$companyId", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value.firstOrNull()
        } ?: return AppResult.Failure(AppError.NotFound("company"))
        val verification = AppRows.text(company, "verification_status") ?: return malformed()
        return AppResult.Success(CompanyContext(companyId, role, verification))
    }

    private data class CompanyContext(val companyId: String, val role: String, val verification: String)

    private fun malformed(): AppResult.Failure = AppResult.Failure(AppError.MalformedResponse)
}

class RealCompanyTeamRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CompanyTeamRepository {
    override suspend fun loadTeam(): AppResult<CompanyTeam> {
        val companyId = when (val r = currentCompanyId()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val memberships = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "user_id,role", "company_id" to "eq.$companyId", "is_active" to "eq.true", "order" to "created_at.asc", "limit" to "200")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val myId = currentUserId() ?: return AppResult.Failure(AppError.Unauthorized)
        val myRole = memberships.firstOrNull { AppRows.text(it, "user_id") == myId }?.let { AppRows.text(it, "role") }
            ?: return AppResult.Failure(AppError.Forbidden("company_membership_required"))
        val members = memberships.map { row ->
            val id = AppRows.text(row, "user_id") ?: return malformedTeam()
            val role = AppRows.text(row, "role") ?: return malformedTeam()
            // RLS لا يتيح للشركة بيانات الملف الشخصي أو البريد؛ لا نخترع بيانات شخصية.
            TeamMember(id, "عضو", "ع", "", CompanyMapper.role(role.lowercase(Locale.ROOT)))
        }
        return AppResult.Success(CompanyTeam(members, CompanyMapper.role(myRole.lowercase(Locale.ROOT))))
    }

    override suspend fun addMember(draft: NewMemberDraft): AppResult<CompanyTeam> {
        val companyId = when (val r = currentCompanyId()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val role = CompanyMapper.fromRole(draft.role).uppercase(Locale.ROOT)
        val result = gateway.rpcRow(
            "set_company_member",
            mapOf("p_company_id" to companyId, "p_user_id" to draft.userId.trim(), "p_role" to role, "p_is_active" to true)
        )
        if (result is AppResult.Failure) return result
        return loadTeam()
    }

    private suspend fun currentCompanyId(): AppResult<String> {
        val uid = currentUserId()?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "company_id", "user_id" to "eq.$uid", "is_active" to "eq.true", "order" to "created_at.asc", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val id = AppRows.text(rows.firstOrNull(), "company_id")
            ?: return AppResult.Failure(AppError.NotFound("company"))
        return AppResult.Success(id)
    }

    private fun malformedTeam(): AppResult.Failure = AppResult.Failure(AppError.MalformedResponse)
}

class RealCompanyOpportunityRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CompanyOpportunityRepository {
    override suspend fun loadOpportunities(): AppResult<List<CompanyOpportunity>> {
        val companyId = when (val r = currentCompanyId()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val rows = when (val r = gateway.rows(
            "rest/v1/opportunities",
            mapOf("select" to "id,type,title,status,description,deadline,requires_cv,job_details(employment_type)", "company_id" to "eq.$companyId", "order" to "created_at.desc", "limit" to "200")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        return mapOpportunities(rows)
    }

    override suspend fun loadOpportunity(opportunityId: String): AppResult<CompanyOpportunity> {
        val companyId = when (val r = currentCompanyId()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val rows = when (val r = gateway.rows(
            "rest/v1/opportunities",
            mapOf("select" to "id,type,title,status,description,deadline,requires_cv,job_details(employment_type)", "id" to "eq.$opportunityId", "company_id" to "eq.$companyId", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val item = when (val r = mapOpportunities(rows)) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value.firstOrNull()
        } ?: return AppResult.Failure(AppError.NotFound("opportunity"))
        return AppResult.Success(item)
    }

    override suspend fun createOpportunity(draft: CompanyOpportunityDraft, publish: Boolean): AppResult<CompanyOpportunity> {
        if (draft.kind == OpportunityKind.PROGRAM) return invalid("company_program_not_supported")
        if (publish && draft.kind != OpportunityKind.JOB) return invalid("internship_draft_only")
        val companyId = when (val r = currentCompanyId()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val deadline = DeadlineText.parse(draft.deadlineText)?.let(Iso8601::format)
        val args = linkedMapOf<String, Any?>(
            "p_company_id" to companyId,
            "p_title" to draft.title.trim(),
            "p_description" to draft.description.trim(),
            "p_location" to null,
            "p_attendance_mode" to "ONSITE",
            "p_deadline" to deadline,
            "p_experience_level" to "FRESH_GRADUATE"
        )
        val created = if (draft.kind == OpportunityKind.INTERNSHIP) {
            gateway.rpcRow("create_company_internship", args)
        } else {
            gateway.rpcRow(
                "create_company_job",
                args + ("p_employment_type" to "FULL_TIME")
            )
        }
        val row = when (created) {
            is AppResult.Failure -> return created
            is AppResult.Success -> created.value
        }
        val id = AppRows.text(row, "id") ?: return malformed()
        if (draft.requiresCv) {
            val requirement = gateway.rpcRow(
                "set_opportunity_cv_requirement",
                mapOf("p_opportunity_id" to id, "p_required" to true)
            )
            if (requirement is AppResult.Failure) return requirement
        }
        if (publish) {
            if (draft.kind != OpportunityKind.JOB) return invalid("internship_draft_only")
            val published = gateway.rpcRow("publish_company_job", mapOf("p_opportunity_id" to id))
            if (published is AppResult.Failure) return published
        }
        return loadOpportunity(id)
    }

    override suspend fun updateOpportunity(opportunityId: String, draft: CompanyOpportunityDraft): AppResult<CompanyOpportunity> {
        val current = when (val r = loadOpportunity(opportunityId)) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val deadline = DeadlineText.parse(draft.deadlineText)?.let(Iso8601::format)
        val updated = gateway.rpcRow(
            "update_company_job",
            mapOf(
                "p_opportunity_id" to opportunityId,
                "p_title" to draft.title.trim(),
                "p_description" to draft.description.trim(),
                "p_location" to null,
                "p_attendance_mode" to "ONSITE",
                "p_deadline" to deadline
            )
        )
        if (updated is AppResult.Failure) return updated
        if (current.status == CompanyOpportunityStatus.DRAFT) {
            val requirement = gateway.rpcRow(
                "set_opportunity_cv_requirement",
                mapOf("p_opportunity_id" to opportunityId, "p_required" to draft.requiresCv)
            )
            if (requirement is AppResult.Failure) return requirement
        } else if (current.requiresCv != draft.requiresCv) {
            return invalid("cv_requirement_locked_after_publish")
        }
        return loadOpportunity(opportunityId)
    }

    override suspend fun publishOpportunity(opportunityId: String): AppResult<CompanyOpportunity> {
        val current = when (val r = loadOpportunity(opportunityId)) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        if (current.kind != OpportunityKind.JOB) return invalid("internship_draft_only")
        val result = gateway.rpcRow("publish_company_job", mapOf("p_opportunity_id" to opportunityId))
        if (result is AppResult.Failure) return result
        return loadOpportunity(opportunityId)
    }

    override suspend fun closeOpportunity(opportunityId: String): AppResult<CompanyOpportunity> {
        val current = when (val r = loadOpportunity(opportunityId)) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        if (current.kind != OpportunityKind.JOB) return invalid("internship_draft_only")
        val result = gateway.rpcRow("close_company_job", mapOf("p_opportunity_id" to opportunityId))
        if (result is AppResult.Failure) return result
        return loadOpportunity(opportunityId)
    }

    private suspend fun mapOpportunities(rows: List<Map<String, Any?>>): AppResult<List<CompanyOpportunity>> {
        val items = ArrayList<CompanyOpportunity>(rows.size)
        for (row in rows) {
            val id = AppRows.text(row, "id") ?: return malformed()
            val title = AppRows.text(row, "title") ?: return malformed()
            val status = when (AppRows.text(row, "status")) {
                "DRAFT" -> CompanyOpportunityStatus.DRAFT
                "ACTIVE" -> CompanyOpportunityStatus.PUBLISHED
                "CLOSED", "EXPIRED", "CANCELLED" -> CompanyOpportunityStatus.CLOSED
                else -> return malformed()
            }
            val employment = AppRows.text(AppRows.child(row, "job_details"), "employment_type")
            val kind = if (employment == "INTERNSHIP") OpportunityKind.INTERNSHIP else OpportunityKind.JOB
            val countRows = when (val r = gateway.rows(
                "rest/v1/applications",
                mapOf("select" to "id", "opportunity_id" to "eq.$id", "limit" to "500")
            )) {
                is AppResult.Failure -> return r
                is AppResult.Success -> r.value
            }
            items += CompanyOpportunity(
                id = id,
                title = title,
                kind = kind,
                status = status,
                description = AppRows.text(row, "description").orEmpty(),
                deadlineEpochMillis = AppRows.text(row, "deadline")?.let(Iso8601::parseMillis),
                requiresCv = AppRows.flag(row, "requires_cv") ?: false,
                applicantCount = countRows.size
            )
        }
        return AppResult.Success(items)
    }

    private suspend fun currentCompanyId(): AppResult<String> {
        val uid = currentUserId()?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "company_id", "user_id" to "eq.$uid", "is_active" to "eq.true", "order" to "created_at.asc", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val id = AppRows.text(rows.firstOrNull(), "company_id")
            ?: return AppResult.Failure(AppError.NotFound("company"))
        return AppResult.Success(id)
    }

    private fun invalid(code: String) = AppResult.Failure(AppError.Validation(code))
    private fun malformed() = AppResult.Failure(AppError.MalformedResponse)
}

class RealApplicantRepository(
    private val gateway: BackendGateway,
    private val clock: AppClock,
    private val currentUserId: suspend () -> String?
) : ApplicantRepository {
    override suspend fun loadApplicants(filter: ApplicantFilter, page: PageRequest): AppResult<Page<ApplicantSummary>> {
        val companyId = when (val r = currentCompanyId()) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val rows = when (val r = gateway.rows(
            "rest/v1/applications",
            mapOf("select" to "id,opportunity_id,applied_at,status,status_source,opportunities(title,company_id)", "opportunities.company_id" to "eq.$companyId", "order" to "applied_at.desc", "limit" to (page.limit + 1).toString(), "offset" to (page.cursor?.toIntOrNull() ?: 0).toString())
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val companyRows = rows.filter { AppRows.text(AppRows.child(it, "opportunities"), "company_id") != null }
        val summaries = ArrayList<ApplicantSummary>()
        for ((index, row) in companyRows.withIndex()) {
            if (AppRows.text(row, "status") == "WITHDRAWN") continue
            val status = statusFromBackend(AppRows.text(row, "status") ?: return malformedPage())
            if (!filter.matches(status)) continue
            val id = AppRows.text(row, "id") ?: return malformedPage()
            val title = AppRows.text(AppRows.child(row, "opportunities"), "title") ?: "فرصة"
            val created = AppRows.text(row, "applied_at") ?: return malformedPage()
            summaries += ApplicantSummary(id, (page.cursor?.toIntOrNull() ?: 0) + index + 1, title, ApplicantMapper.ageDays(Iso8601.parseMillis(created), clock.nowEpochSeconds() * 1000), status)
        }
        val hasMore = summaries.size > page.limit
        val items = summaries.take(page.limit)
        return AppResult.Success(Page(items, hasMore, if (hasMore) ((page.cursor?.toIntOrNull() ?: 0) + page.limit).toString() else null))
    }

    override suspend fun loadApplicant(applicantId: String): AppResult<ApplicantDetail> {
        val rows = when (val r = gateway.rows(
            "rest/v1/applications",
            mapOf("select" to "id,opportunity_id,applied_at,status,status_source,opportunities(title,company_id)", "id" to "eq.$applicantId", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val row = rows.firstOrNull() ?: return AppResult.Failure(AppError.NotFound("application"))
        val opportunity = AppRows.child(row, "opportunities")
        val companyId = AppRows.text(opportunity, "company_id") ?: return AppResult.Failure(AppError.Forbidden("not_company_application"))
        val uid = currentUserId()?.takeIf { it.isNotBlank() } ?: return AppResult.Failure(AppError.Unauthorized)
        val membership = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "role", "company_id" to "eq.$companyId", "user_id" to "eq.$uid", "is_active" to "eq.true", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value.firstOrNull()
        } ?: return AppResult.Failure(AppError.Forbidden("company_membership_required"))
        val role = AppRows.text(membership, "role") ?: return malformedDetail()
        val companyState = when (val r = gateway.rows(
            "rest/v1/companies",
            mapOf("select" to "verification_status", "id" to "eq.$companyId", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value.firstOrNull()
        } ?: return AppResult.Failure(AppError.NotFound("company"))
        val verified = AppRows.text(companyState, "verification_status") == "VERIFIED"
        if (AppRows.text(row, "status") == "WITHDRAWN") {
            return AppResult.Failure(AppError.NotFound("active_application"))
        }
        val status = statusFromBackend(AppRows.text(row, "status") ?: return malformedDetail())
        val created = AppRows.text(row, "applied_at") ?: return malformedDetail()
        val historyRows = when (val r = gateway.rows(
            "rest/v1/application_status_history",
            mapOf("select" to "old_status,new_status,changed_at", "application_id" to "eq.$applicantId", "order" to "changed_at.asc", "limit" to "100")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val history = buildList {
            add(ApplicantEvent(null, Iso8601.parseMillis(created)))
            historyRows.forEach { event ->
                val newStatus = AppRows.text(event, "new_status") ?: return malformedDetail()
                val at = AppRows.text(event, "changed_at") ?: return malformedDetail()
                add(ApplicantEvent(statusFromBackend(newStatus), Iso8601.parseMillis(at)))
            }
        }
        return AppResult.Success(
            ApplicantDetail(
                id = applicantId,
                number = 1,
                opportunityTitle = AppRows.text(opportunity, "title") ?: "فرصة",
                ageDays = ApplicantMapper.ageDays(Iso8601.parseMillis(created), clock.nowEpochSeconds() * 1000),
                status = status,
                // RLS لا يتيح تفاصيل ملف CV للشركة؛ نعرض عدم توفره بدل بيانات وهمية.
                cv = null,
                history = history,
                allowedNext = allowedNext(status),
                canDecide = role != "VIEWER" && verified && AppRows.text(row, "status_source") != "SEED_SAMPLE" && status !in setOf(ApplicantStatus.ACCEPTED, ApplicantStatus.REJECTED)
            )
        )
    }

    override suspend fun decide(applicantId: String, status: ApplicantStatus): AppResult<ApplicantDetail> {
        val backendStatus = when (status) {
            ApplicantStatus.REVIEW -> "UNDER_REVIEW"
            ApplicantStatus.SHORTLISTED -> "SHORTLISTED"
            ApplicantStatus.INTERVIEW -> "INTERVIEW"
            ApplicantStatus.ACCEPTED -> "ACCEPTED"
            ApplicantStatus.REJECTED -> "REJECTED"
            ApplicantStatus.NEW -> return AppResult.Failure(AppError.Validation("invalid_application_status"))
        }
        val updated = gateway.rpcRow(
            "update_application_status",
            mapOf("p_application_id" to applicantId, "p_status" to backendStatus, "p_note" to null)
        )
        if (updated is AppResult.Failure) return updated
        return loadApplicant(applicantId)
    }

    private suspend fun currentCompanyId(): AppResult<String> {
        val uid = currentUserId()?.takeIf { it.isNotBlank() } ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = when (val r = gateway.rows(
            "rest/v1/company_memberships",
            mapOf("select" to "company_id", "user_id" to "eq.$uid", "is_active" to "eq.true", "order" to "created_at.asc", "limit" to "1")
        )) {
            is AppResult.Failure -> return r
            is AppResult.Success -> r.value
        }
        val id = AppRows.text(rows.firstOrNull(), "company_id")
            ?: return AppResult.Failure(AppError.NotFound("company"))
        return AppResult.Success(id)
    }

    private fun statusFromBackend(value: String): ApplicantStatus = when (value) {
        "SUBMITTED" -> ApplicantStatus.NEW
        "SAMPLE_UNDER_REVIEW" -> ApplicantStatus.REVIEW
        "SAMPLE_INTERVIEW" -> ApplicantStatus.INTERVIEW
        "SAMPLE_ACCEPTED" -> ApplicantStatus.ACCEPTED
        "SAMPLE_REJECTED" -> ApplicantStatus.REJECTED
        "UNDER_REVIEW" -> ApplicantStatus.REVIEW
        "SHORTLISTED" -> ApplicantStatus.SHORTLISTED
        "INTERVIEW" -> ApplicantStatus.INTERVIEW
        "ACCEPTED" -> ApplicantStatus.ACCEPTED
        "REJECTED" -> ApplicantStatus.REJECTED
        else -> throw IllegalArgumentException("Unknown application status")
    }

    private fun allowedNext(status: ApplicantStatus): Set<ApplicantStatus> = when (status) {
        ApplicantStatus.NEW -> setOf(ApplicantStatus.REVIEW, ApplicantStatus.REJECTED)
        ApplicantStatus.REVIEW -> setOf(ApplicantStatus.SHORTLISTED, ApplicantStatus.REJECTED)
        ApplicantStatus.SHORTLISTED -> setOf(ApplicantStatus.INTERVIEW, ApplicantStatus.REJECTED)
        ApplicantStatus.INTERVIEW -> setOf(ApplicantStatus.ACCEPTED, ApplicantStatus.REJECTED)
        ApplicantStatus.ACCEPTED, ApplicantStatus.REJECTED -> emptySet()
    }

    private fun malformedPage() = AppResult.Failure(AppError.MalformedResponse)
    private fun malformedDetail() = AppResult.Failure(AppError.MalformedResponse)
}
