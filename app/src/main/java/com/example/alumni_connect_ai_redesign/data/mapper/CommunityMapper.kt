package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.AchievementHighlightDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityFeedPageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FeedOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.MemberSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto
import com.example.alumni_connect_ai_redesign.domain.model.AchievementHighlight
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.CommunityFeedPage
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.FeedOpportunityCard
import com.example.alumni_connect_ai_redesign.domain.model.MemberSuggestion
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor

/** التحويل من شكل الشبكة لنماذج المجتمع. */
object CommunityMapper {

    fun toDomain(dto: SocialActorDto): SocialActor = SocialActor(
        id = dto.id,
        displayName = dto.display_name,
        subtitle = dto.subtitle,
        initial = dto.initial,
        isOrganization = when (dto.actor_type) {
            "person" -> false
            "organization" -> true
            else -> throw TransportFailure(TransportError.Parse)
        },
        isVerified = dto.verified,
        canPublish = dto.can_publish,
        companyRole = when (dto.company_role) {
            null -> null
            "OWNER" -> CompanyRole.OWNER
            "RECRUITER" -> CompanyRole.RECRUITER
            "VIEWER" -> CompanyRole.VIEWER
            else -> throw TransportFailure(TransportError.Parse)
        }
    )

    fun toDomain(dto: FeedOpportunityDto): FeedOpportunityCard = FeedOpportunityCard(
        id = dto.id,
        opportunityId = dto.opportunity_id,
        companyName = dto.company_name,
        companyInitial = dto.company_initial,
        title = dto.title,
        summary = dto.summary
    )

    fun toDomain(dto: CommunityPostDto): CommunityPost = CommunityPost(
        id = dto.id,
        author = toDomain(dto.author),
        body = dto.body,
        postedAt = AppInstant(Iso8601.parseMillis(dto.posted_at)),
        channelLabel = dto.channel_label,
        mediaUrl = dto.media_url,
        likeCount = dto.like_count,
        commentCount = dto.comment_count,
        likedByMe = dto.liked_by_me,
        savedByMe = dto.saved_by_me
    )

    fun toDomain(dto: AchievementHighlightDto): AchievementHighlight = AchievementHighlight(
        id = dto.id,
        eyebrow = dto.eyebrow,
        personName = dto.person_name,
        message = dto.message,
        initial = dto.initial,
        congratsCount = dto.congrats_count,
        note = dto.note,
        congratulatedByMe = dto.congratulated_by_me
    )

    fun toDomain(dto: MemberSuggestionDto): MemberSuggestion = MemberSuggestion(
        id = dto.id,
        title = dto.title,
        subtitle = dto.subtitle,
        initials = dto.initials
    )

    fun toDomain(dto: CommunityFeedPageDto): CommunityFeedPage = CommunityFeedPage(
        posts = dto.posts.map { toDomain(it) },
        highlight = dto.highlight?.let { toDomain(it) },
        suggestion = dto.suggestion?.let { toDomain(it) },
        nextCursor = dto.next_cursor,
        hasMore = dto.has_more,
        opportunity = dto.opportunity?.let { toDomain(it) }
    )
}
