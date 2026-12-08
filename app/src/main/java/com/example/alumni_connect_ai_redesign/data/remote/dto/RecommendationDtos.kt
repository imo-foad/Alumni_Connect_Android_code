package com.example.alumni_connect_ai_redesign.data.remote.dto

/**
 * شكل التوصية في الشبكة.
 *
 * [kind] نص من السيرفر (job / training / training_program)، و[avatar_tint] نص
 * hex زي `#EDE6D6`، و[starts_at] نص ISO-8601 — التحويل كله في الـ mapper.
 */
data class RecommendedOpportunityDto(
    val id: String,
    val title: String,
    val organization_name: String,
    val organization_initial: String,
    val kind: String,
    val match_score: Int,
    val skills: List<String>,
    val badge: String?,
    val avatar_tint: String?,
    val target: String,
    /** من الـ recommend edge function: band + المهارات + الأسباب + الشرح. اختياري. */
    val match: MatchExplanationDto? = null
)

/** مهارة بمعرّف واسم. */
data class SkillRefDto(val id: String, val name: String)

/** شرح التوافق. `band`: strong / good / fair. */
data class MatchExplanationDto(
    val band: String,
    val matched_skills: List<SkillRefDto>,
    val missing_skills: List<SkillRefDto>,
    val reasons: List<String>,
    val explanation_ar: String
)

/** صفحة توصيات زي ما السيرفر بيرجّعها. */
data class RecommendationPageDto(
    val items: List<RecommendedOpportunityDto>,
    val has_more: Boolean,
    val next_cursor: String?
)
