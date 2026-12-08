package com.example.alumni_connect_ai_redesign.data.remote.dto

/** سجل التوثيق: [kind] كود (`created`، `verified`، `rejected`، `suspended`) و[at] ISO-8601. */
data class VerificationEventDto(
    val kind: String,
    val at: String
)

/** الملف زي ما الباك إند بيبعته: [verification] و[role] أكواد نصية بتتحوّل في الـmapper. */
data class CompanyProfileDto(
    val id: String,
    val name: String,
    val initial: String,
    val sector: String,
    val city: String,
    val website: String?,
    val description: String,
    val verification: String,
    val role: String,
    val history: List<VerificationEventDto>
)

data class CompanyStatsDto(
    val published_count: Int,
    val draft_count: Int,
    val team_count: Int,
    val new_applicants: Int
)

data class CompanyDashboardDto(
    val profile: CompanyProfileDto,
    val stats: CompanyStatsDto
)

data class CompanyAccessDto(
    val verification: String,
    val role: String
)

data class TeamMemberDto(
    val user_id: String,
    val name: String,
    val initial: String,
    val email: String,
    val role: String
)

data class CompanyTeamDto(
    val members: List<TeamMemberDto>,
    val my_role: String
)

data class CompanyOpportunityDto(
    val id: String,
    val title: String,
    val kind: String,
    val status: String,
    val description: String,
    val deadline: String?,
    val requires_cv: Boolean,
    val applicant_count: Int
)
