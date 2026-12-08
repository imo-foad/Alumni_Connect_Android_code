package com.example.alumni_connect_ai_redesign.data.remote.dto

/** فجوة مهارة في الشبكة. */
data class SkillGapDto(
    val skill: String,
    val note: String,
    val severity: String
)

/** عمود في رسم الطلب على المهارات. */
data class SkillDemandDto(
    val label: String,
    val open_roles: Int,
    val highlighted: Boolean
)

/** البرنامج المقترح للتعلّم. */
data class SuggestedLearningDto(
    val program_id: String,
    val title: String,
    val kind: String,
    val starts_at: String
)

/** كل أرقام شاشة الرؤى في رد واحد. */
data class CareerInsightsDto(
    val gaps: List<SkillGapDto>,
    val demand: List<SkillDemandDto>,
    val suggested: SuggestedLearningDto?
)
