package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AchievementHighlightDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CommunityPostDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FeedOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.MemberSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SocialActorDto

/**
 * بيانات العرض المشتركة بين مستودع التغذية ومستودع الخيط.
 *
 * الاتنين لازم يشوفوا نفس المنشورات بنفس المعرّفات، وإلا الخيط هيفتح على منشور
 * غير اللي المستخدم شافه في التغذية. عشان كده البذور هنا مرة واحدة، وكل مستودع
 * بياخد نسخته منها ويعدّل عليها في الذاكرة.
 */
object CommunitySeed {

    /** معرّفات ثابتة للاختبارات وللعرض. */
    const val ACTOR_PERSON_ID = "actor-sara"
    const val ACTOR_FACULTY_ID = "actor-mona"
    const val ACTOR_ORG_ID = "actor-nile"
    const val ACTOR_ADMIN_ID = "actor-admin"
    const val HIGHLIGHT_ID = "highlight-sara"
    const val SUGGESTION_ID = "suggestion-is-members"

    /** معرّفات المنشورات — الخيط بيفتح على واحد منها. */
    const val POST_ADMIN_DATA_SKILLS = "post-admin-data-skills"
    const val POST_NILE_ANALYST = "post-nile-analyst"
    const val POST_SARA_HACKATHON = "post-sara-hackathon"
    const val POST_ADMIN_CAREER_DAY = "post-admin-career-day"
    const val POST_NILE_INTERN = "post-nile-intern"
    const val POST_SARA_CV_TIPS = "post-sara-cv-tips"

    /** بطاقة فرصة منشورة — ثابتة لحد ما الباك إند يربط الفرص بالمنشورات. */
    fun opportunityCard(): FeedOpportunityDto = FeedOpportunityDto(
        id = "feed-opp-1",
        opportunity_id = "opp-data-analyst",
        company_name = "Nile Analytics",
        company_initial = "N",
        title = "محلل بيانات",
        summary = "وظيفة · القاهرة · هجين"
    )

    fun actors(): List<SocialActorDto> = listOf(
        SocialActorDto(
            id = ACTOR_PERSON_ID,
            display_name = "سارة محمود",
            subtitle = "حساب شخصي · خريج · نظم المعلومات",
            initial = "س",
            actor_type = TYPE_PERSON,
            verified = false,
            can_publish = true
        ),
        SocialActorDto(
            id = ACTOR_FACULTY_ID,
            display_name = "د. منى",
            subtitle = "حساب شخصي · هيئة تدريس · نظم المعلومات",
            initial = "م",
            actor_type = TYPE_PERSON,
            verified = true,
            can_publish = true
        ),
        SocialActorDto(
            id = ACTOR_ORG_ID,
            display_name = "Nile Analytics",
            subtitle = "شركة موثّقة · RECRUITER · can_publish",
            initial = "N",
            actor_type = TYPE_ORGANIZATION,
            verified = true,
            can_publish = true,
            company_role = "RECRUITER"
        )
    )

    fun posts(now: () -> Long): List<CommunityPostDto> {
        val actors = actors()
        return listOf(
                CommunityPostDto(
                id = "post-admin-data-skills",
                author = SocialActorDto(
                    id = ACTOR_ADMIN_ID,
                    display_name = "إدارة الخريجين",
                    subtitle = "منشور مجتمعي",
                    initial = "إ",
                    actor_type = TYPE_ORGANIZATION,
                    verified = true,
                    can_publish = true
                ),
                body = "نشارككم ملخصًا لأهم المهارات التي تساعد على بدء مسار تحليل البيانات. يسعدنا تبادل الخبرات والأسئلة في التعليقات.",
                posted_at = Iso8601.format(now() - HOURS_3),
                channel_label = "منشور مجتمعي · بيانات تجريبية",
                media_url = "https://cdn.alumni.example/community/data-skills.jpg",
                like_count = 87,
                comment_count = 14,
                liked_by_me = false,
                saved_by_me = false
            ),
            CommunityPostDto(
                id = "post-nile-analyst",
                author = actors[1],
                body = "نبحث عن محلل بيانات جديد ينضم لفريق التسويق. مقابلة أولى عن بُعد هذا الأسبوع.",
                posted_at = Iso8601.format(now() - HOUR_1),
                channel_label = "منظمة موثّقة · تغذية المجتمع",
                media_url = null,
                like_count = 24,
                comment_count = 6,
                liked_by_me = true,
                saved_by_me = false
            ),
            CommunityPostDto(
                id = "post-sara-hackathon",
                author = actors[0],
                body = "شاركت اليوم في هاكاثون الجامعة بفكرة تنبؤ بتسرّب الطلاب، وخرجنا بالمركز الثاني. يفرحني إن حد من الخريجين يحب نكمل الفكرة مع بعض.",
                posted_at = Iso8601.format(now() - DAY_1),
                channel_label = "خريج · نظم المعلومات",
                media_url = null,
                like_count = 41,
                comment_count = 9,
                liked_by_me = false,
                saved_by_me = false
            ),
            CommunityPostDto(
                id = "post-admin-career-day",
                author = SocialActorDto(
                    id = ACTOR_ADMIN_ID,
                    display_name = "إدارة الخريجين",
                    subtitle = "منشور مجتمعي",
                    initial = "إ",
                    actor_type = TYPE_ORGANIZATION,
                    verified = true,
                    can_publish = true
                ),
                body = "يوم التوظيف السنوي يوم ١٥ يناير في قاعة المؤتمرات. التسجيل مفتوح لخريجي آخر ثلاث سنوات، والشركات المشاركة هتعلن تدريجيًا.",
                posted_at = Iso8601.format(now() - DAY_2),
                channel_label = "منشور مجتمعي · بيانات تجريبية",
                media_url = null,
                like_count = 132,
                comment_count = 28,
                liked_by_me = false,
                saved_by_me = false
            ),
            CommunityPostDto(
                id = "post-nile-intern",
                author = actors[1],
                body = "فتحنا باب التدريب الصيفي في فريق البيانات. مدة التدريب ثمانية أسابيع، والتقديم من خلال صفحة الفرص في التطبيق.",
                posted_at = Iso8601.format(now() - DAY_4),
                channel_label = "منظمة موثّقة · تغذية المجتمع",
                media_url = null,
                like_count = 18,
                comment_count = 3,
                liked_by_me = false,
                saved_by_me = false
            ),
            CommunityPostDto(
                id = "post-sara-cv-tips",
                author = actors[0],
                body = "أهم حاجة اتعلمتها في مراجعة السير الذاتية: خلّي كل سطر فيه رقم أو نتيجة. «طوّرت لوحة متابعة» أضعف من «طوّرت لوحة متابعة وفّرت ٦ ساعات أسبوعيًا».",
                posted_at = Iso8601.format(now() - DAY_6),
                channel_label = "خريج · نظم المعلومات",
                media_url = null,
                like_count = 64,
                comment_count = 11,
                liked_by_me = false,
                saved_by_me = false
            )
        )
    }

    fun highlight(now: () -> Long): AchievementHighlightDto = AchievementHighlightDto(
        id = HIGHLIGHT_ID,
        eyebrow = "ACHIEVEMENT · THIS WEEK",
        person_name = "سارة محمود · نظم معلومات ٢٠٢٥",
        message = "انضمّت لـ Nile Analytics كـ Data Analyst",
        initial = "س",
        congrats_count = 36,
        note = "تفاعل تجريبي مع المنشور",
        congratulated_by_me = false
    )

    fun suggestion(): MemberSuggestionDto = MemberSuggestionDto(
        id = SUGGESTION_ID,
        title = "اكتشف أعضاء مجتمع نظم المعلومات",
        subtitle = "اقتراحات تواصل · بيانات توضيحية",
        initials = listOf("م", "ه", "ع")
    )

    private const val CHANNEL_NEW = "منشور مجتمعي · تغذية المجتمع"
    private const val TYPE_PERSON = "person"
    private const val TYPE_ORGANIZATION = "organization"

    private const val HOUR_1 = 60L * 60L * 1000L
    private const val HOURS_3 = 3L * HOUR_1
    private const val DAY_1 = 24L * HOUR_1
    private const val DAY_2 = 2L * DAY_1
    private const val DAY_4 = 4L * DAY_1
    private const val DAY_6 = 6L * DAY_1
}
