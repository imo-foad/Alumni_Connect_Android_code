package com.example.alumni_connect_ai_redesign.data.remote.dto

/** هوية نشر في الشبكة. `actor_type` هي `person` أو `organization`. */
data class SocialActorDto(
    val id: String,
    val display_name: String,
    val subtitle: String,
    val initial: String,
    val actor_type: String,
    val verified: Boolean,
    val can_publish: Boolean,
    /** `OWNER` أو `RECRUITER` أو `VIEWER` للجهة؛ null للحساب الشخصي. */
    val company_role: String? = null
)

/** منشور في الشبكة — التاريخ ISO-8601 والعدّادات جاهزة من السيرفر. */
data class CommunityPostDto(
    val id: String,
    val author: SocialActorDto,
    val body: String,
    val posted_at: String,
    val channel_label: String,
    val media_url: String?,
    val like_count: Int,
    val comment_count: Int,
    val liked_by_me: Boolean,
    val saved_by_me: Boolean
)

/** بطاقة الإنجاز في الشبكة. */
data class AchievementHighlightDto(
    val id: String,
    val eyebrow: String,
    val person_name: String,
    val message: String,
    val initial: String,
    val congrats_count: Int,
    val note: String,
    val congratulated_by_me: Boolean
)

/** اقتراح تواصل في الشبكة. */
data class MemberSuggestionDto(
    val id: String,
    val title: String,
    val subtitle: String,
    val initials: List<String>
)

/** بطاقة فرصة في التغذية. `opportunity_id` لسه مش موجود في جدول المنشورات (انظر README). */
data class FeedOpportunityDto(
    val id: String,
    val opportunity_id: String,
    val company_name: String,
    val company_initial: String,
    val title: String,
    val summary: String
)

/** صفحة تغذية في الشبكة. */
data class CommunityFeedPageDto(
    val posts: List<CommunityPostDto>,
    val highlight: AchievementHighlightDto?,
    val suggestion: MemberSuggestionDto?,
    val opportunity: FeedOpportunityDto? = null,
    val next_cursor: String?,
    val has_more: Boolean
)

/** رابط مشاركة منشور. */
data class ShareLinkDto(val url: String)
