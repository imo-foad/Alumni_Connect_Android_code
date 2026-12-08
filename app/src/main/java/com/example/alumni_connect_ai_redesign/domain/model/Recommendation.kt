package com.example.alumni_connect_ai_redesign.domain.model

/** شارة على كارت التوصية (الإطار ١٩): قائمة انتظار فقط / يبدأ قريبًا. */
enum class RecommendationBadge { WAITLIST_ONLY, STARTING_SOON }

/** فلتر تبويبات شاشة التوصيات: الكل / وظائف / تدريب / برامج. */
enum class RecommendationFilter { ALL, JOBS, TRAINING, PROGRAMS }

/**
 * توصية واحدة في شاشة ١٩.
 *
 * [matchScore] درجة توافق محسوبة على السيرفر، و[avatarTint] لون خلفية المربّع
 * (من البيانات، مش من الشاشة). [isProgram] بتحدد إن الكارت يفتح تفاصيل برنامج
 * ولا تفاصيل فرصة.
 */
data class RecommendedOpportunity(
    val id: String,
    val title: String,
    val organizationName: String,
    val organizationInitial: String,
    val kind: RecommendationKind,
    val matchScore: Int,
    val skills: List<String> = emptyList(),
    val badge: RecommendationBadge? = null,
    val avatarTint: Long? = null,
    val isProgram: Boolean = false,
    /** سبب الترشيح؛ null لو السيرفر ما رجّعوش. */
    val explanation: MatchExplanation? = null
)

/**
 * إشارة تفاعل على توصية، بتتبعت للسيرفر عشان ترتيب التوصيات يتعلّم.
 *
 * الأوزان في 0014 (`get_recommendation_candidates`) على آخر ٩٠ يوم لكل مجال:
 * IMPRESSION ‎+0.05، VIEW ‎+0.2، DISMISS ‎-1.2، NOT_INTERESTED ‎-2.0.
 * SAVE و APPLY و REGISTER مش هنا — السيرفر بيسجّلهم لوحده من triggers على
 * `saved_opportunities` و`applications` و`event_registrations`.
 */
enum class RecommendationInteraction { IMPRESSION, VIEW, DISMISS, NOT_INTERESTED }
