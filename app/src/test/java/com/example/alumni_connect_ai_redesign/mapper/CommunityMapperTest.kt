package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.CommunityMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AchievementHighlightDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityFeedPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.MemberSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل المجتمع: نوع الهوية والمنشور واللافتة والاقتراح. */
class CommunityMapperTest {

    private val feature = "CommunityMapper"

    @Test
    fun personAndOrganizationMap() {
        val person = CommunityMapper.toDomain(actor("person"))
        TerminalReport.expectTrue(feature, !person.isOrganization, "person must map to a person actor")

        val organization = CommunityMapper.toDomain(actor("organization"))
        TerminalReport.expectTrue(feature, organization.isOrganization, "organization must map to an organization")
        TerminalReport.step(feature, "actor_type person / organization")
    }

    @Test
    fun unknownActorTypeFailsToParse() {
        expectParse(feature, "unknown actor_type") { CommunityMapper.toDomain(actor("bot")) }
    }

    @Test
    fun postKeepsCountsAndFlags() {
        val post = CommunityMapper.toDomain(postDto())
        TerminalReport.expectEquals(feature, "post-1", post.id)
        TerminalReport.expectEquals(feature, 12, post.likeCount)
        TerminalReport.expectEquals(feature, 3, post.commentCount)
        TerminalReport.expectTrue(feature, post.likedByMe, "liked_by_me must map")
        TerminalReport.expectTrue(feature, post.savedByMe, "saved_by_me must map")
        TerminalReport.expectEquals(feature, "منشور", post.body)
        TerminalReport.step(feature, "CommunityPostDto -> CommunityPost")
    }

    @Test
    fun highlightMaps() {
        val highlight = CommunityMapper.toDomain(
            AchievementHighlightDto(
                id = "hl-1",
                eyebrow = "إنجاز",
                person_name = "سارة",
                message = "مبروك",
                initial = "س",
                congrats_count = 9,
                note = "ملاحظة",
                congratulated_by_me = true
            )
        )
        TerminalReport.expectEquals(feature, "سارة", highlight.personName)
        TerminalReport.expectEquals(feature, 9, highlight.congratsCount)
        TerminalReport.expectTrue(feature, highlight.congratulatedByMe, "congratulated_by_me must map")
        TerminalReport.step(feature, "AchievementHighlightDto -> AchievementHighlight")
    }

    @Test
    fun suggestionMaps() {
        val suggestion = CommunityMapper.toDomain(
            MemberSuggestionDto(
                id = "sug-1",
                title = "أعضاء مقترحون",
                subtitle = "٣ أعضاء",
                initials = listOf("أ", "ب", "ج")
            )
        )
        TerminalReport.expectEquals(feature, 3, suggestion.initials.size)
        TerminalReport.step(feature, "MemberSuggestionDto -> MemberSuggestion")
    }

    @Test
    fun feedAllowsMissingHighlightAndSuggestion() {
        val feed = CommunityMapper.toDomain(
            CommunityFeedPageDto(
                posts = listOf(postDto()),
                highlight = null,
                suggestion = null,
                next_cursor = null,
                has_more = false
            )
        )
        TerminalReport.expectEquals(feature, 1, feed.posts.size)
        TerminalReport.expectTrue(feature, feed.highlight == null, "a missing highlight must stay null")
        TerminalReport.expectTrue(feature, feed.suggestion == null, "a missing suggestion must stay null")
        TerminalReport.step(feature, "CommunityFeedPageDto -> CommunityFeedPage")
    }

    private fun actor(type: String) = SocialActorDto(
        id = "actor-1",
        display_name = "سارة إبراهيم",
        subtitle = "خريجة",
        initial = "س",
        actor_type = type,
        verified = true,
        can_publish = true
    )

    private fun postDto() = CommunityPostDto(
        id = "post-1",
        author = actor("person"),
        body = "منشور",
        posted_at = Iso8601.format(1_767_600_000_000L),
        channel_label = "عام",
        media_url = null,
        like_count = 12,
        comment_count = 3,
        liked_by_me = true,
        saved_by_me = true
    )
}
