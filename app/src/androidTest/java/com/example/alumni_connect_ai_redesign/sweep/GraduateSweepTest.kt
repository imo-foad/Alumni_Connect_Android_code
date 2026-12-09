package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الخريج: التبويبات الخمسة، الجرس، «آخر نشاط»، وكل صفوف الملف
 * الشخصي، وتفاصيل الفرصة والتقديم وخيط المنشور واقتراحات السيرة.
 *
 * الحساب: graduate.demo@alumni.test — الدخول من شاشة الدخول الحقيقية.
 */
@RunWith(AndroidJUnit4::class)
class GraduateSweepTest : ScreenSweepTest() {

    override val roleLabel: String = "GRADUATE"
    override val loginIdentifier: String = DemoAccounts.GRADUATE_EMAIL
    override val homeAnchors: List<String> get() = t(R.string.home_recommendations_label)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_graduate)

    private val home get() = t(R.string.home_recommendations_label)
    private val profile get() = t(R.string.profile_section)
    private val opportunities get() = t(R.string.opp_filter) + t(R.string.opp_empty_title)
    private val community get() = t(R.string.cm_title)
    private val recommendations get() = t(R.string.recommendations_hint)

    private fun toProfile() = Hop("تبويب ملفي", profile) { tap(t(R.string.tab_profile)) }
    private fun toOpportunities() = Hop("تبويب الفرص", opportunities) { tap(t(R.string.tab_opportunities)) }
    private fun toCommunity() = Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }

    @Test
    fun s01_home() = sweepRoot("home — الرئيسية")

    @Test
    fun s02_tab_opportunities() = sweep(
        "opportunities — تبويب الفرص",
        Hop("تبويب الفرص", opportunities) { tap(t(R.string.tab_opportunities)) }
    )

    @Test
    fun s03_tab_community() = sweep(
        "community — تبويب الاجتماعي",
        Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }
    )

    @Test
    fun s04_tab_recommendations() = sweep(
        "recommendations — تبويب التوصيات",
        Hop("تبويب التوصيات", recommendations) { tap(t(R.string.tab_recommendations)) }
    )

    @Test
    fun s05_tab_profile() = sweep(
        "profile — تبويب ملفي",
        Hop("تبويب ملفي", profile) { tap(t(R.string.tab_profile)) }
    )

    @Test
    fun s06_notifications() = sweep(
        "notifications — الإشعارات",
        Hop(
            label = "جرس الإشعارات",
            anchors = t(R.string.ntf_title),
            gone = home
        ) { tapDescription(t(R.string.home_notifications_description)) }
    )

    @Test
    fun s07_activity() = sweep(
        "activity — نشاطي",
        Hop("«الكل» في آخر نشاط", t(R.string.activity_title)) { tap(t(R.string.home_activity_see_all)) }
    )

    @Test
    fun s08_profile_professional() = sweep(
        "profile/professional — الملف المهني",
        toProfile(),
        Hop("صف الملف المهني", t(R.string.prof_title), gone = profile) { tap(t(R.string.profile_row_professional)) }
    )

    @Test
    fun s09_profile_skills() = sweep(
        "profile/skills — المهارات",
        toProfile(),
        Hop("صف المهارات", t(R.string.skills_title), gone = profile) { tap(t(R.string.profile_row_skills)) }
    )

    @Test
    fun s10_profile_career() = sweep(
        "profile/career — المسار الوظيفي",
        toProfile(),
        Hop("صف المسار الوظيفي", t(R.string.career_title), gone = profile) { tap(t(R.string.profile_row_career)) }
    )

    @Test
    fun s11_profile_credentials() = sweep(
        "profile/credentials — الإنجازات",
        toProfile(),
        Hop("صف الإنجازات", t(R.string.credentials_title), gone = profile) { tap(t(R.string.profile_row_credentials)) }
    )

    @Test
    fun s12_profile_insights() = sweep(
        "insights — رؤى مهنية",
        toProfile(),
        Hop("صف رؤى مهنية", t(R.string.insights_demand_label) + t(R.string.insights_empty), gone = profile) { tap(t(R.string.insights_title)) }
    )

    @Test
    fun s13_profile_cv() = sweep(
        "cv — سيري الذاتية",
        toProfile(),
        Hop("صف سيري الذاتية", t(R.string.cv_lede), gone = profile) { tap(t(R.string.profile_row_cv)) }
    )

    @Test
    fun s14_profile_academic() = sweep(
        "profile/academic — المعلومات الأكاديمية",
        toProfile(),
        Hop("صف المعلومات الأكاديمية", t(R.string.acad_banner) + t(R.string.acad_empty_body), gone = profile) { tap(t(R.string.profile_row_academic)) }
    )

    @Test
    fun s15_profile_identities() = sweep(
        "identities — هوياتي",
        toProfile(),
        Hop("صف هوياتي", t(R.string.identities_lede), gone = profile) { tap(t(R.string.identities_title)) }
    )

    @Test
    fun s16_profile_settings() = sweep(
        "settings — الإعدادات",
        toProfile(),
        Hop("صف الإعدادات", t(R.string.set_section_language), gone = profile) { tap(t(R.string.profile_row_settings)) }
    )

    @Test
    fun s17_community_create_post() = sweep(
        "community/create — إنشاء منشور",
        toCommunity(),
        Hop("زر منشور جديد", t(R.string.cp_title), gone = community) { tapDescription(t(R.string.cm_new_post)) }
    )

    @Test
    fun s18_opportunity_detail() = sweep(
        "opportunities/{id} — تفاصيل الفرصة",
        toOpportunities(),
        Hop("أول كارت فرصة", t(R.string.opp_detail_title), gone = opportunities) { tapFirstContentRow() }
    )

    @Test
    fun s19_apply() = sweep(
        "apply/{id} — التقديم",
        toOpportunities(),
        Hop("أول كارت فرصة", t(R.string.opp_detail_title), gone = opportunities) { tapFirstContentRow() },
        Hop("زر «تقدّم الآن»", t(R.string.apply_cv_section), gone = t(R.string.opp_detail_title)) {
            tap(t(R.string.opp_apply))
        }
    )

    @Test
    fun s20_thread() = sweep(
        "community/{id}/thread — خيط المنشور",
        toCommunity(),
        Hop("زر «تعليق» تحت أول منشور", t(R.string.th_composer_hint)) {
            tapFirstContaining(textFragment(R.string.cm_comments))
        }
    )

    @Test
    fun s21_cv_suggestions() = sweep(
        "cv/suggestions/{id} — اقتراحات السيرة",
        toProfile(),
        Hop("صف سيري الذاتية", t(R.string.cv_lede), gone = profile) { tap(t(R.string.profile_row_cv)) },
        Hop("زر «تحليل السيرة»", t(R.string.cvs_title), gone = t(R.string.cv_analyze)) { tap(t(R.string.cv_analyze)) }
    )

    @Test
    fun s22_activity_detail() = sweep(
        "applications|registrations/{id} — تفاصيل من نشاطي",
        Hop("«الكل» في آخر نشاط", t(R.string.activity_title)) { tap(t(R.string.home_activity_see_all)) },
        Hop(
            label = "أول صف في نشاطي",
            anchors = t(R.string.application_title) + t(R.string.registration_title),
            gone = t(R.string.activity_title)
        ) { tapFirstContentRow() }
    )
}
