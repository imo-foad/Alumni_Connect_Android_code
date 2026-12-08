package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerInsightsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDemandDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillGapDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SuggestedLearningDto

/**
 * نتيجة `rpc/get_skill_gaps` و`rpc/get_career_market_insights` إلى [CareerInsightsDto].
 *
 * - الفجوات: كل مهارة ناقصة في توصياتك، بعدد التوصيات اللي محتاجاها. شدة الفجوة
 *   (استنتاج مش من السيرفر): ٣ توصيات أو أكتر = فجوة، أقل = متوسطة.
 * - الطلب: أعلى مهارات في الوظائف والتدريبات المفتوحة. المهارة اللي مش عندك
 *   (`priority_skill_gaps`) بتتظلّل.
 * - المقترح: أول برنامج تدريب مفتوح بيغطي فجوة وبيبدأ في المستقبل.
 */
object InsightRowMapper {
    const val MAX_GAPS = 4
    const val MAX_DEMAND = 4
    const val MAX_LEARNING_CANDIDATES = 10
    const val GAP_THRESHOLD = 3L

    fun learningIds(gaps: List<Map<String, Any?>>): List<String> {
        val ids = LinkedHashSet<String>()
        for (gap in gaps) {
            for (item in AppRows.children(gap, "learning_opportunities")) {
                val id = AppRows.text(item, "opportunity_id") ?: continue
                if (AppRows.text(item, "type") == "TRAINING") ids.add(id)
            }
        }
        return ids.take(MAX_LEARNING_CANDIDATES)
    }

    fun insights(
        gaps: List<Map<String, Any?>>,
        market: Map<String, Any?>,
        upcoming: Map<String, Any?>?
    ): CareerInsightsDto {
        val gapDtos = gaps.mapNotNull { gap(it) }.take(MAX_GAPS)
        val priority = AppRows.children(market, "priority_skill_gaps")
            .mapNotNull { AppRows.text(it, "skill_id") }
            .toSet()
        val demand = AppRows.children(market, "top_demand_skills").mapNotNull { row ->
            val name = AppRows.text(row, "canonical_name") ?: return@mapNotNull null
            SkillDemandDto(
                label = name,
                open_roles = (AppRows.number(row, "job_count") ?: 0L).toInt(),
                highlighted = AppRows.text(row, "skill_id") in priority
            )
        }.take(MAX_DEMAND)
        return CareerInsightsDto(gaps = gapDtos, demand = demand, suggested = suggested(upcoming))
    }

    private fun gap(row: Map<String, Any?>): SkillGapDto? {
        val name = AppRows.text(row, "canonical_name") ?: AppRows.text(row, "skill_id") ?: return null
        val count = AppRows.number(row, "recommendations_count") ?: 0L
        return SkillGapDto(
            skill = name,
            note = if (count == 1L) "مطلوبة في فرصة واحدة مقترحة لك" else "مطلوبة في $count فرص مقترحة لك",
            severity = if (count >= GAP_THRESHOLD) "gap" else "medium"
        )
    }

    private fun suggested(row: Map<String, Any?>?): SuggestedLearningDto? {
        if (row == null) return null
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        val startMillis = AppRows.millis(row, "start_at") ?: return null
        return SuggestedLearningDto(
            program_id = id,
            title = title,
            kind = "training",
            starts_at = Iso8601.format(startMillis)
        )
    }
}
