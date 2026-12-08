package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.data.remote.dto.OpportunityRowDto
import com.example.alumni_connect_ai_redesign.domain.model.DocumentKind
import com.example.alumni_connect_ai_redesign.domain.model.DocumentRequirement
import com.example.alumni_connect_ai_redesign.domain.model.Eligibility
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentType
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillRequirement

/** التحويل الوحيد من صفوف الفرص لنماذج الدومين. */
object OpportunityMapper {

    /**
     * - JOB و INTERNSHIP زي ما هم، وأي نوع تاني (TRAINING) = PROGRAM.
     * - مفتوحة = status ACTIVE والموعد النهائي لسه ما عداش.
     * - مفيش موعد نهائي = بنستخدم end_at ثم start_at، ولو مفيش = 0.
     * - ما فيش عمود requires_cv (باك إند أقدم) = المطلوب CV للوظيفة والتدريب الداخلي.
     */
    fun toOpportunity(dto: OpportunityRowDto, saved: Boolean, nowMillis: Long): Opportunity {
        val kind = when (dto.type) {
            "JOB" -> OpportunityKind.JOB
            "INTERNSHIP" -> OpportunityKind.INTERNSHIP
            else -> OpportunityKind.PROGRAM
        }
        val deadline = PostgresTimestamp.parseMillis(dto.deadline)
        val open = dto.status == "ACTIVE" && (deadline == null || deadline >= nowMillis)
        val organization = dto.company_name?.takeIf { it.isNotBlank() }
            ?: dto.organizer_name?.takeIf { it.isNotBlank() }
            ?: ""
        return Opportunity(
            id = dto.id,
            title = dto.title,
            organizationName = organization,
            organizationInitial = organization.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "؟",
            organizationVerified = dto.company_verification_status == "VERIFIED",
            location = locationLabel(dto),
            kind = kind,
            employmentType = when (dto.employment_type) {
                "FULL_TIME" -> EmploymentType.FULL_TIME
                "PART_TIME" -> EmploymentType.PART_TIME
                else -> EmploymentType.FLEXIBLE
            },
            status = if (open) OpportunityStatus.OPEN else OpportunityStatus.CLOSED,
            deadlineEpochMillis = deadline
                ?: PostgresTimestamp.parseMillis(dto.end_at)
                ?: PostgresTimestamp.parseMillis(dto.start_at)
                ?: 0L,
            publishedAtEpochMillis = PostgresTimestamp.parseMillis(dto.created_at) ?: 0L,
            isSaved = saved,
            requiresCv = dto.requires_cv ?: (kind != OpportunityKind.PROGRAM)
        )
    }

    fun toDetail(
        dto: OpportunityRowDto,
        saved: Boolean,
        nowMillis: Long,
        eligibilityFailures: List<String>,
        hasActiveCv: Boolean,
        ownedSkillIds: Set<String>
    ): OpportunityDetail {
        val opportunity = toOpportunity(dto, saved, nowMillis)
        return OpportunityDetail(
            opportunity = opportunity,
            eligibility = Eligibility(
                isEligible = opportunity.status == OpportunityStatus.OPEN && eligibilityFailures.isEmpty(),
                hasActiveCv = hasActiveCv
            ),
            documents = if (opportunity.requiresCv) {
                listOf(DocumentRequirement(kind = DocumentKind.ACTIVE_CV, isMandatory = true))
            } else {
                emptyList()
            },
            skills = dto.skills
                .sortedByDescending { it.is_required }
                .map { SkillRequirement(name = it.name ?: it.skill_id, matched = it.skill_id in ownedSkillIds) },
            description = dto.description.orEmpty()
        )
    }

    private fun locationLabel(dto: OpportunityRowDto): String = when {
        !dto.location.isNullOrBlank() -> dto.location
        dto.attendance_mode == "ONLINE" -> "أونلاين"
        dto.attendance_mode == "HYBRID" -> "هجين"
        else -> ""
    }
}
