package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.MatchExplanationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillRefDto
import com.example.alumni_connect_ai_redesign.domain.model.MatchBand
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** شرح التوافق: الفئة والمهارات، وفئة غير معروفة = فشل تحليل. */
class MatchExplanationMapperTest {

    private val feature = "MatchExplanationMapper"

    private fun dto(band: String) = MatchExplanationDto(
        band = band,
        matched_skills = listOf(SkillRefDto("s1", "SQL")),
        missing_skills = listOf(SkillRefDto("s2", "Python")),
        reasons = listOf("سبب"),
        explanation_ar = "شرح"
    )

    @Test
    fun everyBandMapsWithSkillsAndText() {
        mapOf("strong" to MatchBand.STRONG, "good" to MatchBand.GOOD, "fair" to MatchBand.FAIR).forEach { (code, band) ->
            val result = RecommendationMapper.toDomain(dto(code))
            TerminalReport.expectEquals("$feature/$code", band, result.band)
            TerminalReport.expectEquals(feature, "SQL", result.matchedSkills.single().name)
            TerminalReport.expectEquals(feature, "s2", result.missingSkills.single().id)
            TerminalReport.expectEquals(feature, "شرح", result.explanationAr)
        }
        TerminalReport.step(feature, "bands")
    }

    @Test
    fun unknownBandFailsToParse() {
        expectParse(feature, "unknown band") { RecommendationMapper.toDomain(dto("excellent")) }
    }
}
