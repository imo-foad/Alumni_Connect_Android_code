package com.example.alumni_connect_ai_redesign.domain.model

/**
 * هوية النشر (Social Actor) — الشخص أو الجهة اللي المنشور بيطلع باسمها.
 *
 * التصميم بيسمّيها actors: الحساب الشخصي للخريج، أو شركة/إدارة موثّقة.
 * [canPublish] بتحكم ظهور الهوية في شاشة إنشاء منشور (الإطار ٢٥)، وبتيجي من
 * `get_my_social_actors` زي ما مكتوب في التصميم نفسه.
 */
data class SocialActor(
    val id: String,
    val displayName: String,
    /** سطر الهوية: "حساب شخصي · خريج · نظم المعلومات" أو "شركة موثّقة · RECRUITER · can_publish". */
    val subtitle: String,
    /** الحرف أو الحروف اللي تظهر في الصورة الرمزية. */
    val initial: String,
    /** الجهة بتترسم بمربع وأيقونة مبنى، الشخص بدايرة وحرف. */
    val isOrganization: Boolean,
    val isVerified: Boolean,
    val canPublish: Boolean,
    /** دور المستخدم في الشركة لو الهوية جهة؛ null للحساب الشخصي. */
    val companyRole: CompanyRole? = null
)

/**
 * منشور في تغذية المجتمع (الإطار ٢٣).
 *
 * [channelLabel] هو أول جزء من سطر المنشور تحت الاسم ("منشور مجتمعي · بيانات
 * تجريبية")، والباقي (منذ كذا) بيتحسب في طبقة العرض.
 */
data class CommunityPost(
    val id: String,
    val author: SocialActor,
    val body: String,
    val postedAt: AppInstant,
    val channelLabel: String,
    /** رابط صورة المنشور إن وجد؛ العرض بيحط بديل محايد لو التحميل مش متاح. */
    val mediaUrl: String?,
    val likeCount: Int,
    val commentCount: Int,
    val likedByMe: Boolean,
    val savedByMe: Boolean
)

/** بطاقة الإنجاز الداكنة (`.feat`) أعلى التغذية. */
data class AchievementHighlight(
    val id: String,
    val eyebrow: String,
    val personName: String,
    val message: String,
    val initial: String,
    val congratsCount: Int,
    val note: String,
    val congratulatedByMe: Boolean
)

/** اقتراح تواصل في آخر التغذية. */
data class MemberSuggestion(
    val id: String,
    val title: String,
    val subtitle: String,
    val initials: List<String>
)

/** صفحة واحدة من التغذية — الترقيم بالكورسور زي باقي القوائم. */
data class CommunityFeedPage(
    val posts: List<CommunityPost>,
    val highlight: AchievementHighlight?,
    val suggestion: MemberSuggestion?,
    val nextCursor: String?,
    val hasMore: Boolean,
    val opportunity: FeedOpportunityCard? = null
)

/** خيارات المنشور (الإطار ٢٤). */
enum class PostAction { SAVE, SHARE, REPORT }

/** أخطاء مسودة المنشور — بتتحوّل لنص عرض في الطبقة دي بس. */
enum class PostDraftError { NO_ACTOR, EMPTY_BODY, BODY_TOO_LONG, TOO_MANY_ATTACHMENTS }
