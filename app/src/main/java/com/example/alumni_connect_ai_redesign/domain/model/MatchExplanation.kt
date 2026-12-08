package com.example.alumni_connect_ai_redesign.domain.model

/** فئة التوافق كما يحددها السيرفر (مش محسوبة في الواجهة). */
enum class MatchBand { STRONG, GOOD, FAIR }

/** مهارة بمعرّفها واسمها المعروض. */
data class MatchSkill(val id: String, val name: String)

/**
 * "ليه الترشيح ده؟": المهارات المتطابقة والناقصة وأسباب وشرح بالعربي.
 * درجة التوافق نفسها في [RecommendedOpportunity.matchScore] وهي تعكس تطابق المهارات والملف، مش احتمال القبول.
 */
data class MatchExplanation(
    val band: MatchBand,
    val matchedSkills: List<MatchSkill>,
    val missingSkills: List<MatchSkill>,
    val reasons: List<String>,
    val explanationAr: String
)
