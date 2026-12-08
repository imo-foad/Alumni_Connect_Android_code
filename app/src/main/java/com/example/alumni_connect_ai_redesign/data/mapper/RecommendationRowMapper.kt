package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.dto.MatchExplanationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendedOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillRefDto
import kotlin.math.roundToInt

/**
 * عناصر `functions/v1/recommend` إلى [RecommendedOpportunityDto].
 *
 * - JOB = وظيفة (kind job)، INTERNSHIP = تدريب (kind training، وبيفتح شاشة الفرصة)،
 *   TRAINING = برنامج (kind training_program، وبيفتح شاشة البرنامج). التقسيم ده استنتاج
 *   من الإطار ١٩ (الفلاتر وظائف / تدريب / برامج)، مش حاجة السيرفر بيقولها.
 * - الشارة: WAITLIST_ONLY = قائمة انتظار، UPCOMING = قريبًا. OPEN بدون شارة.
 * - الدرجة band: HIGH قوي، GOOD جيد، MEDIUM و LOW مقبول.
 */
object RecommendationRowMapper {
    private const val KIND_JOB = "job"
    private const val KIND_TRAINING = "training"
    private const val KIND_PROGRAM = "training_program"

    fun skillIds(items: List<Map<String, Any?>>): List<String> {
        val ids = LinkedHashSet<String>()
        for (item in items) {
            ids.addAll(strings(item["matched_skill_ids"]))
            ids.addAll(strings(item["missing_skill_ids"]))
        }
        return ids.toList()
    }

    fun item(row: Map<String, Any?>, names: Map<String, String>): RecommendedOpportunityDto? {
        val opportunity = AppRows.child(row, "opportunity")
        val id = AppRows.text(row, "opportunity_id") ?: AppRows.text(opportunity, "id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val (kind, target) = when (AppRows.text(opportunity, "type")) {
            "JOB" -> KIND_JOB to "opportunity"
            "INTERNSHIP" -> KIND_TRAINING to "opportunity"
            "TRAINING" -> KIND_PROGRAM to "program"
            else -> return null
        }
        val organization = AppRows.organization(opportunity)
        val matched = strings(row["matched_skill_ids"])
        val missing = strings(row["missing_skill_ids"])
        return RecommendedOpportunityDto(
            id = id,
            title = title,
            organization_name = organization,
            organization_initial = AppRows.initial(organization),
            kind = kind,
            match_score = score(row["score"]),
            skills = matched.map { names[it] ?: it }.take(MAX_SKILL_TAGS),
            badge = when (AppRows.text(row, "availability_status")) {
                "WAITLIST_ONLY" -> "waitlist_only"
                "UPCOMING" -> "starting_soon"
                else -> null
            },
            avatar_tint = null,
            target = target,
            match = MatchExplanationDto(
                band = when (AppRows.text(row, "band")) {
                    "HIGH" -> "strong"
                    "GOOD" -> "good"
                    else -> "fair"
                },
                matched_skills = matched.map { SkillRefDto(it, names[it] ?: it) },
                missing_skills = missing.map { SkillRefDto(it, names[it] ?: it) },
                reasons = strings(row["reasons"]),
                explanation_ar = AppRows.text(row, "explanation_ar") ?: ""
            )
        )
    }

    private fun score(value: Any?): Int = when (value) {
        is Double -> value.roundToInt()
        is Long -> value.toInt()
        is String -> value.toDoubleOrNull()?.roundToInt() ?: 0
        else -> 0
    }

    private fun strings(value: Any?): List<String> =
        MiniJson.asList(value).orEmpty().filterIsInstance<String>()

    private const val MAX_SKILL_TAGS = 3
}
