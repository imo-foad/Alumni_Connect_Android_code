package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.AdminDashboardDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.AdminGrantReceiptDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.DeletionRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.IdentityRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ModerationLogEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ModerationReportDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.OwnershipReceiptDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PlatformJobDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ReviewCompanyDto
import com.example.alumni_connect_ai_redesign.domain.model.AdminDashboard
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantReceipt
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipReceipt
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobStatus
import com.example.alumni_connect_ai_redesign.domain.model.ReportReason
import com.example.alumni_connect_ai_redesign.domain.model.ReportTarget
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany

/** تحويل كيانات الأدمن من شكل الشبكة للدومين. أي كود غير معروف = خطأ تحويل. */
object AdminMapper {

    fun toDomain(dto: AdminDashboardDto): AdminDashboard = AdminDashboard(
        companiesToReview = dto.companies_to_review,
        openReports = dto.open_reports,
        deletionRequests = dto.deletion_requests,
        platformJobs = dto.platform_jobs
    )

    fun toDomain(dto: ReviewCompanyDto): ReviewCompany = ReviewCompany(
        id = dto.id,
        name = dto.name,
        initial = dto.initial,
        creatorName = dto.creator_name,
        createdAtMillis = Iso8601.parseMillis(dto.created_at),
        verification = CompanyMapper.verification(dto.verification),
        history = dto.history.map { CompanyMapper.toDomain(it) }
    )

    fun toDomain(dto: IdentityRequestDto): IdentityRequest = IdentityRequest(
        id = dto.id,
        kind = identityKind(dto.kind),
        department = dto.department,
        graduationYear = dto.graduation_year,
        requestedAtMillis = Iso8601.parseMillis(dto.requested_at),
        maskedRef = dto.masked_ref
    )

    fun toDomain(dto: ModerationReportDto): ModerationReport = ModerationReport(
        id = dto.id,
        reason = reason(dto.reason),
        target = target(dto.target),
        reportCount = dto.report_count,
        ageHours = dto.age_hours,
        excerpt = dto.excerpt
    )

    fun toDomain(dto: ModerationLogEntryDto): ModerationLogEntry = ModerationLogEntry(
        id = dto.id,
        action = action(dto.action),
        target = target(dto.target),
        reason = dto.reason,
        atMillis = Iso8601.parseMillis(dto.at),
        canRestore = dto.can_restore
    )

    fun toDomain(dto: PlatformJobDto): PlatformJob = PlatformJob(
        id = dto.id,
        title = dto.title,
        description = dto.description,
        status = jobStatus(dto.status),
        applicantCount = dto.applicant_count
    )

    fun toDomain(dto: DeletionRequestDto): DeletionRequest = DeletionRequest(
        id = dto.id,
        requestedAtMillis = Iso8601.parseMillis(dto.requested_at)
    )

    fun toDomain(dto: AdminGrantReceiptDto): AdminGrantReceipt = AdminGrantReceipt(
        userId = dto.user_id,
        action = when (dto.action) {
            "grant" -> AdminGrantAction.GRANT
            "revoke" -> AdminGrantAction.REVOKE
            else -> throw TransportFailure(TransportError.Parse)
        },
        atMillis = Iso8601.parseMillis(dto.at)
    )

    fun toDomain(dto: OwnershipReceiptDto): OwnershipReceipt = OwnershipReceipt(
        companyId = dto.company_id,
        kind = when (dto.kind) {
            "owner" -> OwnershipKind.OWNER
            "creator" -> OwnershipKind.CREATOR
            else -> throw TransportFailure(TransportError.Parse)
        },
        newUserId = dto.new_user_id,
        atMillis = Iso8601.parseMillis(dto.at)
    )

    fun identityKind(value: String): IdentityKind = when (value) {
        "graduate" -> IdentityKind.GRADUATE
        "student" -> IdentityKind.STUDENT
        "faculty" -> IdentityKind.FACULTY
        "company" -> IdentityKind.COMPANY
        "admin" -> IdentityKind.ADMIN
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun reason(value: String): ReportReason = when (value) {
        "spam" -> ReportReason.SPAM
        "harassment" -> ReportReason.HARASSMENT
        "misinformation" -> ReportReason.MISINFORMATION
        "other" -> ReportReason.OTHER
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun target(value: String): ReportTarget = when (value) {
        "post" -> ReportTarget.POST
        "comment" -> ReportTarget.COMMENT
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun action(value: String): ModerationAction = when (value) {
        "hide" -> ModerationAction.HIDE
        "remove" -> ModerationAction.REMOVE
        "dismiss" -> ModerationAction.DISMISS
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromAction(value: ModerationAction): String = when (value) {
        ModerationAction.HIDE -> "hide"
        ModerationAction.REMOVE -> "remove"
        ModerationAction.DISMISS -> "dismiss"
    }

    fun jobStatus(value: String): PlatformJobStatus = when (value) {
        "draft" -> PlatformJobStatus.DRAFT
        "published" -> PlatformJobStatus.PUBLISHED
        "closed" -> PlatformJobStatus.CLOSED
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromJobStatus(value: PlatformJobStatus): String = when (value) {
        PlatformJobStatus.DRAFT -> "draft"
        PlatformJobStatus.PUBLISHED -> "published"
        PlatformJobStatus.CLOSED -> "closed"
    }

    fun fromCompanyDecision(value: CompanyDecision): String = when (value) {
        CompanyDecision.VERIFY -> "verify"
        CompanyDecision.REJECT -> "reject"
        CompanyDecision.SUSPEND -> "suspend"
    }

    fun fromIdentityDecision(value: IdentityDecision): String = when (value) {
        IdentityDecision.APPROVE -> "approve"
        IdentityDecision.REJECT -> "reject"
    }

    fun fromDeletionDecision(value: DeletionDecision): String = when (value) {
        DeletionDecision.APPROVE -> "approve"
        DeletionDecision.REJECT -> "reject"
    }
}
