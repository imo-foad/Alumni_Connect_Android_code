package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.InsightMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerInsightsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDemandDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillGapDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SuggestedLearningDto
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.SkillGapSeverity
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل تحليلات السوق: شدة الفجوة ونوع التعلّم المقترح. */
class InsightMapperTest {

    private val feature = "InsightMapper"

    @Test
    fun everySeverityMaps() {
        mapOf(
            "gap" to SkillGapSeverity.GAP,
            "medium" to SkillGapSeverity.MEDIUM
        ).forEach { (code, severity) ->
            val insights = InsightMapper.toDomain(dto(gaps = listOf(SkillGapDto("SQL", "مطلوب", code))))
            TerminalReport.expectEquals("$feature/$code", severity, insights.gaps.first().severity)
            TerminalReport.step(feature, "severity = $code")
        }
    }

    @Test
    fun unknownSeverityFailsToParse() {
        expectParse(feature, "unknown severity") {
            InsightMapper.toDomain(dto(gaps = listOf(SkillGapDto("SQL", "مطلوب", "low"))))
        }
    }

    @Test
    fun everyLearningKindMaps() {
        mapOf(
            "training" to ProgramKind.TRAINING,
            "workshop" to ProgramKind.WORKSHOP,
            "course" to ProgramKind.COURSE
        ).forEach { (code, kind) ->
            val insights = InsightMapper.toDomain(dto(suggested = learning(code)))
            TerminalReport.expectEquals("$feature/$code", kind, insights.suggested?.kind)
            TerminalReport.step(feature, "learning kind = $code")
        }
    }

    @Test
    fun unknownLearningKindFailsToParse() {
        expectParse(feature, "unknown learning kind") {
            InsightMapper.toDomain(dto(suggested = learning("bootcamp")))
        }
    }

    @Test
    fun missingSuggestionStaysNull() {
        val insights = InsightMapper.toDomain(dto(suggested = null))
        TerminalReport.expectTrue(feature, insights.suggested == null, "a missing suggestion must stay null")
        TerminalReport.expectEquals(feature, 1, insights.demand.size)
        TerminalReport.step(feature, "CareerInsightsDto without a suggestion")
    }

    private fun learning(kind: String) = SuggestedLearningDto(
        program_id = "prog-1",
        title = "Python",
        kind = kind,
        starts_at = Iso8601.format(1_767_600_000_000L)
    )

    private fun dto(
        gaps: List<SkillGapDto> = listOf(SkillGapDto("SQL", "مطلوب", "gap")),
        suggested: SuggestedLearningDto? = learning("training")
    ) = CareerInsightsDto(
        gaps = gaps,
        demand = listOf(SkillDemandDto("تحليل بيانات", 24, true)),
        suggested = suggested
    )
}
