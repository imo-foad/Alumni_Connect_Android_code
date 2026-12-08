package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendationPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendedOpportunityDto
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationBadge
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل التوصيات: النوع واللافتة ولون الأفاتار. */
class RecommendationMapperTest {

    private val feature = "RecommendationMapper"

    @Test
    fun everyKindMaps() {
        mapOf(
            "job" to RecommendationKind.JOB,
            "training" to RecommendationKind.TRAINING,
            "training_program" to RecommendationKind.TRAINING_PROGRAM
        ).forEach { (code, kind) ->
            val item = RecommendationMapper.toDomain(dto(kind = code))
            TerminalReport.expectEquals("$feature/$code", kind, item.kind)
            TerminalReport.step(feature, "kind = $code")
        }
    }

    @Test
    fun unknownKindFailsToParse() {
        expectParse(feature, "unknown kind") { RecommendationMapper.toDomain(dto(kind = "internship")) }
    }

    @Test
    fun everyBadgeMapsAndNullStaysNull() {
        mapOf(
            "waitlist_only" to RecommendationBadge.WAITLIST_ONLY,
            "starting_soon" to RecommendationBadge.STARTING_SOON
        ).forEach { (code, badge) ->
            val item = RecommendationMapper.toDomain(dto(badge = code))
            TerminalReport.expectEquals("$feature/$code", badge, item.badge)
            TerminalReport.step(feature, "badge = $code")
        }

        val none = RecommendationMapper.toDomain(dto(badge = null))
        TerminalReport.expectTrue(feature, none.badge == null, "a missing badge must stay null")
        TerminalReport.step(feature, "badge = null")
    }

    @Test
    fun unknownBadgeFailsToParse() {
        expectParse(feature, "unknown badge") { RecommendationMapper.toDomain(dto(badge = "hot")) }
    }

    @Test
    fun tintParsesHexWithAlpha() {
        val item = RecommendationMapper.toDomain(dto(tint = "#EDE6D6"))
        TerminalReport.expectEquals(feature, 0xFFEDE6D6L, item.avatarTint)
        TerminalReport.step(feature, "avatar_tint = #EDE6D6")
    }

    @Test
    fun badTintFailsToParse() {
        expectParse(feature, "tint with the wrong length") {
            RecommendationMapper.toDomain(dto(tint = "#EDE6D"))
        }
        expectParse(feature, "tint that is not hex") {
            RecommendationMapper.toDomain(dto(tint = "#ZZZZZZ"))
        }
    }

    @Test
    fun missingTintStaysNull() {
        val item = RecommendationMapper.toDomain(dto(tint = null))
        TerminalReport.expectTrue(feature, item.avatarTint == null, "a missing tint must stay null")
        TerminalReport.step(feature, "avatar_tint = null")
    }

    @Test
    fun pageKeepsPaging() {
        val page = RecommendationMapper.toDomain(
            RecommendationPageDto(items = listOf(dto()), has_more = true, next_cursor = "cursor-2")
        )
        TerminalReport.expectEquals(feature, 1, page.items.size)
        TerminalReport.expectTrue(feature, page.hasMore, "has_more must map")
        TerminalReport.step(feature, "RecommendationPageDto -> Page")
    }

    private fun dto(
        kind: String = "job",
        badge: String? = null,
        tint: String? = "#EDE6D6"
    ) = RecommendedOpportunityDto(
        id = "rec-1",
        title = "محلل بيانات",
        organization_name = "Nile Analytics",
        organization_initial = "N",
        kind = kind,
        match_score = 92,
        skills = listOf("SQL"),
        badge = badge,
        avatar_tint = tint,
        target = "op-1"
    )
}
