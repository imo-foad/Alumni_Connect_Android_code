package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.MatchExplanationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendationPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendedOpportunityDto
import com.example.alumni_connect_ai_redesign.domain.model.MatchBand
import com.example.alumni_connect_ai_redesign.domain.model.MatchExplanation
import com.example.alumni_connect_ai_redesign.domain.model.MatchSkill
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationBadge
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity

/**
 * التحويل من شكل الشبكة للتوصيات.
 *
 * أي نص مش معروف (نوع توصية أو شارة) بيرمي Parse بدل ما يعدّي قيمة غلط.
 * لون المربّع بييجي نص hex وبيتحوّل لـ Long هنا، فالشاشة ما بتعرفش صيغة الشبكة.
 */
object RecommendationMapper {

    fun toDomain(dto: RecommendationPageDto): Page<RecommendedOpportunity> = Page(
        items = dto.items.map { toDomain(it) },
        hasMore = dto.has_more,
        nextCursor = dto.next_cursor
    )

    fun toDomain(dto: RecommendedOpportunityDto): RecommendedOpportunity =
        RecommendedOpportunity(
            id = dto.id,
            title = dto.title,
            organizationName = dto.organization_name,
            organizationInitial = dto.organization_initial,
            kind = kind(dto.kind),
            matchScore = dto.match_score,
            skills = dto.skills,
            badge = dto.badge?.let { badge(it) },
            avatarTint = dto.avatar_tint?.let { tint(it) },
            isProgram = dto.target == TARGET_PROGRAM,
            explanation = dto.match?.let { toDomain(it) }
        )

    fun toDomain(dto: MatchExplanationDto): MatchExplanation = MatchExplanation(
        band = when (dto.band) {
            "strong" -> MatchBand.STRONG
            "good" -> MatchBand.GOOD
            "fair" -> MatchBand.FAIR
            else -> throw TransportFailure(TransportError.Parse)
        },
        matchedSkills = dto.matched_skills.map { MatchSkill(it.id, it.name) },
        missingSkills = dto.missing_skills.map { MatchSkill(it.id, it.name) },
        reasons = dto.reasons,
        explanationAr = dto.explanation_ar
    )

    private fun kind(value: String): RecommendationKind = when (value) {
        "job" -> RecommendationKind.JOB
        "training" -> RecommendationKind.TRAINING
        "training_program" -> RecommendationKind.TRAINING_PROGRAM
        else -> throw TransportFailure(TransportError.Parse)
    }

    private fun badge(value: String): RecommendationBadge = when (value) {
        "waitlist_only" -> RecommendationBadge.WAITLIST_ONLY
        "starting_soon" -> RecommendationBadge.STARTING_SOON
        else -> throw TransportFailure(TransportError.Parse)
    }

    /** `#RRGGBB` -> 0xFFRRGGBB */
    private fun tint(value: String): Long {
        val hex = value.removePrefix("#")
        if (hex.length != 6) throw TransportFailure(TransportError.Parse)
        return hex.toLongOrNull(16)?.let { 0xFF000000L or it }
            ?: throw TransportFailure(TransportError.Parse)
    }

    private const val TARGET_PROGRAM = "program"
}
