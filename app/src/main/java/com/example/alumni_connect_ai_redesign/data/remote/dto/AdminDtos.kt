package com.example.alumni_connect_ai_redesign.data.remote.dto

/** أرقام اللوحة. */
data class AdminDashboardDto(
    val companies_to_review: Int,
    val open_reports: Int,
    val deletion_requests: Int,
    val platform_jobs: Int
)

/** [verification] كود (`pending`...)، [created_at] ISO-8601، و[history] نفس شكل ملف الشركة. */
data class ReviewCompanyDto(
    val id: String,
    val name: String,
    val initial: String,
    val creator_name: String,
    val created_at: String,
    val verification: String,
    val history: List<VerificationEventDto>
)

/** [kind] كود هوية (`graduate`, `student`...)، و[masked_ref] مخفي جزئيًا من السيرفر. */
data class IdentityRequestDto(
    val id: String,
    val kind: String,
    val department: String,
    val graduation_year: Int?,
    val requested_at: String,
    val masked_ref: String
)

/** [reason] كود (`spam`...)، [target] (`post`|`comment`). */
data class ModerationReportDto(
    val id: String,
    val reason: String,
    val target: String,
    val report_count: Int,
    val age_hours: Int,
    val excerpt: String
)

/** [action] كود (`hide`|`remove`|`dismiss`). */
data class ModerationLogEntryDto(
    val id: String,
    val action: String,
    val target: String,
    val reason: String,
    val at: String,
    val can_restore: Boolean
)

/** [status] كود (`draft`|`published`|`closed`). */
data class PlatformJobDto(
    val id: String,
    val title: String,
    val description: String,
    val status: String,
    val applicant_count: Int
)

data class DeletionRequestDto(
    val id: String,
    val requested_at: String
)

data class AdminGrantReceiptDto(
    val user_id: String,
    val action: String,
    val at: String
)

data class OwnershipReceiptDto(
    val company_id: String,
    val kind: String,
    val new_user_id: String,
    val at: String
)
