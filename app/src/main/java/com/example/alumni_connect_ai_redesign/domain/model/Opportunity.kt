package com.example.alumni_connect_ai_redesign.domain.model

/** نوع الفرصة — بيطابق الشريط المقسّم في شاشة القائمة (وظائف/تدريب/برامج). */
enum class OpportunityKind { JOB, INTERNSHIP, PROGRAM }

/** حالة التقديم على الفرصة. */
enum class OpportunityStatus { OPEN, CLOSED }

/** نظام العمل — بيظهر كشريحة في تفاصيل الفرصة ("دوام كامل"). */
enum class EmploymentType { FULL_TIME, PART_TIME, FLEXIBLE }

/** المستند المطلوب في التقديم. */
enum class DocumentKind { ACTIVE_CV }

/**
 * فرصة معروضة في القائمة (الإطار ١٠) وبيتبني عليها التفاصيل (الإطار ١١).
 *
 * [isSaved] هي علامة الحفظ (أيقونة الكتاب)، و[organizationVerified] هي
 * "منشأة موثّقة" في التفاصيل.
 */
data class Opportunity(
    val id: String,
    val title: String,
    val organizationName: String,
    val organizationInitial: String,
    val organizationTint: Long? = null,
    val organizationVerified: Boolean = false,
    val location: String,
    val kind: OpportunityKind,
    val employmentType: EmploymentType,
    val status: OpportunityStatus,
    val deadlineEpochMillis: Long,
    val publishedAtEpochMillis: Long = 0L,
    val isSaved: Boolean = false,
    val requiresCv: Boolean = true
)

/** مهارة مطلوبة، و[matched] بتحدد شكل الشريحة (غامقة = عندك المهارة). */
data class SkillRequirement(
    val name: String,
    val matched: Boolean
)

/** مستند مطلوب في التقديم. */
data class DocumentRequirement(
    val kind: DocumentKind,
    val isMandatory: Boolean
)

/**
 * شروط التقديم اللي بتظهر في لافتة التفاصيل.
 *
 * [isEligible] بتحكم نص اللافتة، و[hasActiveCv] بتظهر في السطر التاني
 * ("لديك سيرة نشطة ومحللة").
 */
data class Eligibility(
    val isEligible: Boolean,
    val hasActiveCv: Boolean
)

/** تفاصيل الفرصة الكاملة — بتتحمّل لوحدها لما الشاشة تفتح. */
data class OpportunityDetail(
    val opportunity: Opportunity,
    val eligibility: Eligibility,
    val documents: List<DocumentRequirement> = emptyList(),
    val skills: List<SkillRequirement> = emptyList(),
    val description: String = ""
)
