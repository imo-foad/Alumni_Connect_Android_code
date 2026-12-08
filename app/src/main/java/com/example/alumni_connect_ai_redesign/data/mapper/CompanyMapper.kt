package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyAccessDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyDashboardDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyTeamDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.TeamMemberDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.VerificationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDashboard
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompanyProfile
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyStats
import com.example.alumni_connect_ai_redesign.domain.model.CompanyTeam
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.TeamMember
import com.example.alumni_connect_ai_redesign.domain.model.VerificationEvent
import com.example.alumni_connect_ai_redesign.domain.model.VerificationEventKind

/** تحويل كيانات الشركة من شكل الشبكة للدومين. أي كود غير معروف = خطأ تحويل مش قيمة افتراضية. */
object CompanyMapper {

    fun toDomain(dto: CompanyProfileDto): CompanyProfile = CompanyProfile(
        id = dto.id,
        name = dto.name,
        initial = dto.initial,
        sector = dto.sector,
        city = dto.city,
        website = dto.website,
        description = dto.description,
        verification = verification(dto.verification),
        role = role(dto.role),
        history = dto.history.map { toDomain(it) }
    )

    fun toDomain(dto: VerificationEventDto): VerificationEvent = VerificationEvent(
        kind = eventKind(dto.kind),
        atEpochMillis = Iso8601.parseMillis(dto.at)
    )

    fun toDomain(dto: CompanyDashboardDto): CompanyDashboard = CompanyDashboard(
        profile = toDomain(dto.profile),
        stats = CompanyStats(
            publishedCount = dto.stats.published_count,
            draftCount = dto.stats.draft_count,
            teamCount = dto.stats.team_count,
            newApplicants = dto.stats.new_applicants
        )
    )

    fun toDomain(dto: CompanyAccessDto): CompanyAccess = CompanyAccess(
        verification = verification(dto.verification),
        role = role(dto.role)
    )

    fun toDomain(dto: CompanyTeamDto): CompanyTeam = CompanyTeam(
        members = dto.members.map { toDomain(it) },
        myRole = role(dto.my_role)
    )

    fun toDomain(dto: TeamMemberDto): TeamMember = TeamMember(
        userId = dto.user_id,
        name = dto.name,
        initial = dto.initial,
        email = dto.email,
        role = role(dto.role)
    )

    fun toDomain(dto: CompanyOpportunityDto): CompanyOpportunity = CompanyOpportunity(
        id = dto.id,
        title = dto.title,
        kind = kind(dto.kind),
        status = status(dto.status),
        description = dto.description,
        deadlineEpochMillis = dto.deadline?.let { Iso8601.parseMillis(it) },
        requiresCv = dto.requires_cv,
        applicantCount = dto.applicant_count
    )

    fun verification(value: String): CompanyVerification = when (value) {
        "pending_review" -> CompanyVerification.PENDING
        "verified" -> CompanyVerification.VERIFIED
        "rejected" -> CompanyVerification.REJECTED
        "suspended" -> CompanyVerification.SUSPENDED
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromVerification(value: CompanyVerification): String = when (value) {
        CompanyVerification.PENDING -> "pending_review"
        CompanyVerification.VERIFIED -> "verified"
        CompanyVerification.REJECTED -> "rejected"
        CompanyVerification.SUSPENDED -> "suspended"
    }

    fun role(value: String): CompanyRole = when (value) {
        "owner" -> CompanyRole.OWNER
        "recruiter" -> CompanyRole.RECRUITER
        "viewer" -> CompanyRole.VIEWER
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromRole(value: CompanyRole): String = when (value) {
        CompanyRole.OWNER -> "owner"
        CompanyRole.RECRUITER -> "recruiter"
        CompanyRole.VIEWER -> "viewer"
    }

    fun eventKind(value: String): VerificationEventKind = when (value) {
        "created" -> VerificationEventKind.CREATED
        "verified" -> VerificationEventKind.VERIFIED
        "rejected" -> VerificationEventKind.REJECTED
        "suspended" -> VerificationEventKind.SUSPENDED
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun status(value: String): CompanyOpportunityStatus = when (value) {
        "draft" -> CompanyOpportunityStatus.DRAFT
        "published" -> CompanyOpportunityStatus.PUBLISHED
        "closed" -> CompanyOpportunityStatus.CLOSED
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromStatus(value: CompanyOpportunityStatus): String = when (value) {
        CompanyOpportunityStatus.DRAFT -> "draft"
        CompanyOpportunityStatus.PUBLISHED -> "published"
        CompanyOpportunityStatus.CLOSED -> "closed"
    }

    fun kind(value: String): OpportunityKind = when (value) {
        "job" -> OpportunityKind.JOB
        "internship" -> OpportunityKind.INTERNSHIP
        "program" -> OpportunityKind.PROGRAM
        else -> throw TransportFailure(TransportError.Parse)
    }

    fun fromKind(value: OpportunityKind): String = when (value) {
        OpportunityKind.JOB -> "job"
        OpportunityKind.INTERNSHIP -> "internship"
        OpportunityKind.PROGRAM -> "program"
    }
}
