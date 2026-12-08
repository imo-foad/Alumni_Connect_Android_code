package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerInsightsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDemandDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillGapDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SuggestedLearningDto
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.SkillDemand
import com.example.alumni_connect_ai_redesign.domain.model.SkillGap
import com.example.alumni_connect_ai_redesign.domain.model.SkillGapSeverity
import com.example.alumni_connect_ai_redesign.domain.model.SuggestedLearning

/** التحويل من شكل الشبكة لرؤى مهنية. */
object InsightMapper {

    fun toDomain(dto: CareerInsightsDto): CareerInsights = CareerInsights(
        gaps = dto.gaps.map { toDomain(it) },
        demand = dto.demand.map { toDomain(it) },
        suggested = dto.suggested?.let { toDomain(it) }
    )

    private fun toDomain(dto: SkillGapDto): SkillGap = SkillGap(
        skill = dto.skill,
        note = dto.note,
        severity = when (dto.severity) {
            "gap" -> SkillGapSeverity.GAP
            "medium" -> SkillGapSeverity.MEDIUM
            else -> throw TransportFailure(TransportError.Parse)
        }
    )

    private fun toDomain(dto: SkillDemandDto): SkillDemand = SkillDemand(
        label = dto.label,
        openRoles = dto.open_roles,
        highlighted = dto.highlighted
    )

    private fun toDomain(dto: SuggestedLearningDto): SuggestedLearning = SuggestedLearning(
        programId = dto.program_id,
        title = dto.title,
        kind = when (dto.kind) {
            "training" -> ProgramKind.TRAINING
            "workshop" -> ProgramKind.WORKSHOP
            "course" -> ProgramKind.COURSE
            else -> throw TransportFailure(TransportError.Parse)
        },
        startsAt = AppInstant(Iso8601.parseMillis(dto.starts_at))
    )
}
