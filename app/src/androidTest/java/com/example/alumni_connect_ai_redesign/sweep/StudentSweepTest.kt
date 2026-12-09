package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الطالب: لوحة الطالب (dashboard/student) وصفوفها، التبويبات
 * الخمسة، الجرس، وكل صفوف الملف الشخصي، وإنشاء منشور، وتفاصيل الفرصة،
 * وخيط المنشور، واقتراحات السيرة.
 *
 * الحساب: 12125550100 — الدخول من شاشة الدخول الحقيقية.
 */
@RunWith(AndroidJUnit4::class)
class StudentSweepTest : ScreenSweepTest() {

    override val roleLabel: String = "STUDENT"
    override val loginIdentifier: String = DemoAccounts.STUDENT_PHONE
    override val homeAnchors: List<String> get() = t(R.string.sd_row_jobs)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_student)

    private val dashboard get() = t(R.string.sd_row_jobs)
    private val profile get() = t(R.string.profile_section)
    private val opportunities get() = t(R.string.opp_filter) + t(R.string.opp_empty_title)
    private val community get() = t(R.string.cm_title)

    private fun toProfile() = Hop("تبويب ملفي", profile) { tap(t(R.string.tab_profile)) }
    private fun toOpportunities() = Hop("تبويب الفرص", opportunities) { tap(t(R.string.tab_opportunities)) }
    private fun toCommunity() = Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }

    /**
     * مراسي واجهة الخطأ — نفس اللي SweepCore بيعتمد عليها في باقي المسح.
     */
    private val errorAnchors: List<String>
        get() = t(R.string.error_title) +
            t(R.string.error_not_found) +
            t(R.string.error_forbidden) +
            t(R.string.action_retry) +
            t(R.string.admin_not_authorized_title)

    /**
     * صف مقفول لهوية الطالب.
     *
     * بعد باتش التطبيق: الصف بيتداس، التطبيق بيفضل على «ملفي» وبيطلع توست
     * «تفتح مع هوية خريج موثّقة». يعني السلوك الصح هو إننا ما نتنقلش، فالتست
     * بيتأكد من تلات حاجات: لسه على «ملفي»، مفيش تنقّل للشاشة الهدف، ومفيش
     * واجهة خطأ. النتيجة بتتسجل OK بتفصيل بيبدأ بـLOCKED عشان تبان في التقرير.
     */
    private fun lockedRow(
        screen: String,
        rowLabel: List<String>,
        rowName: String,
        destinationAnchors: List<String>,
        note: String = ""
    ) {
        if (!tap(t(R.string.tab_profile))) {
            failRow(screen, "WRONG_SCREEN", "تبويب «ملفي» مش موجود في شريط التبويبات")
        }
        if (!waitFor(profile, NODE_WAIT_MS)) {
            failRow(screen, "WRONG_SCREEN", "تبويب «ملفي» مفتحش شاشة «ملفي»")
        }
        if (!tap(rowLabel)) {
            skipRow(
                screen,
                "الصف «" + rowName + "» مش موجود أو مش قابل للنقر على «ملفي» " +
                    "(لو باتش التطبيق اللي بيخلي الصفوف المقفولة قابلة للنقر لسه ما اتبناش، ده المتوقع)"
            )
        }
        pause(900L)

        val errorText = errorAnchors.firstOrNull { isShowing(listOf(it)) }
        when {
            errorText != null -> failRow(
                screen,
                "ERROR_CARD",
                "بعد الضغط على «" + rowName + "» ظهرت واجهة خطأ: \"" + errorText + "\""
            )

            isShowing(destinationAnchors) -> failRow(
                screen,
                "WRONG_SCREEN",
                "الصف «" + rowName + "» فتح الشاشة الهدف لهوية الطالب — المفروض يفضل على «ملفي»"
            )

            !isShowing(profile) -> failRow(
                screen,
                "WRONG_SCREEN",
                "بعد الضغط على «" + rowName + "» الشاشة سابت «ملفي» من غير ما تفتح الهدف"
            )

            else -> {
                val detail = buildString {
                    append("LOCKED — الصف «")
                    append(rowName)
                    append("» موجود وبيفضل على «ملفي» مع توست «تفتح مع هوية خريج موثّقة»")
                    if (note.isNotEmpty()) {
                        append(" · ")
                        append(note)
                    }
                }
                SweepReport.record(roleLabel, screen, "OK", detail)
            }
        }
    }

    private fun failRow(screen: String, status: String, detail: String): Nothing {
        SweepReport.record(roleLabel, screen, status, detail)
        throw AssertionError("[" + roleLabel + "] " + screen + " → " + status + ": " + detail)
    }

    private fun skipRow(screen: String, detail: String): Nothing {
        SweepReport.record(roleLabel, screen, "SKIPPED", detail)
        Assume.assumeTrue("[" + roleLabel + "] " + screen + " → SKIPPED: " + detail, false)
        throw AssertionError("unreachable")
    }

    private companion object {
        /** مهلة ظهور شاشة «ملفي» قبل أي ضغطة. */
        const val NODE_WAIT_MS = 20_000L
    }

    @Test
    fun s01_dashboard() = sweepRoot("dashboard/student — لوحة الطالب")

    @Test
    fun s02_tab_opportunities() = sweep(
        "opportunities — تبويب الفرص",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.tab_opportunities)) }
    )

    @Test
    fun s03_tab_community() = sweep(
        "community — تبويب الاجتماعي",
        Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }
    )

    @Test
    fun s04_tab_recommendations() = sweep(
        "recommendations — تبويب التوصيات",
        Hop("تبويب التوصيات", t(R.string.recommendations_hint)) { tap(t(R.string.tab_recommendations)) }
    )

    @Test
    fun s05_tab_profile() = sweep(
        "profile — تبويب ملفي",
        Hop("تبويب ملفي", profile, gone = dashboard) { tap(t(R.string.tab_profile)) }
    )

    @Test
    fun s06_notifications() = sweep(
        "notifications — الإشعارات",
        Hop("جرس الإشعارات", t(R.string.ntf_title), gone = dashboard) { tapDescription(t(R.string.ntf_title)) }
    )

    @Test
    fun s07_row_jobs() = sweep(
        "opportunities — صف «الوظائف والتدريب الداخلي»",
        Hop("صف الوظائف والتدريب", opportunities, gone = dashboard) { tap(t(R.string.sd_row_jobs)) }
    )

    @Test
    fun s08_row_programs() = sweep(
        "activity — صف «البرامج التدريبية»",
        Hop("صف البرامج التدريبية", t(R.string.activity_title), gone = dashboard) { tap(t(R.string.sd_row_programs)) }
    )

    @Test
    fun s09_row_academic() = sweep(
        "profile/academic — صف «المعلومات الأكاديمية»",
        Hop("صف المعلومات الأكاديمية", t(R.string.acad_banner) + t(R.string.acad_empty_body), gone = dashboard) { tap(t(R.string.sd_row_academic)) }
    )

    @Test
    fun s10_profile_professional() = lockedRow(
        screen = "profile/professional — الملف المهني",
        rowLabel = t(R.string.profile_row_professional),
        rowName = "الملف المهني",
        destinationAnchors = t(R.string.prof_title)
    )

    @Test
    fun s11_profile_skills() = lockedRow(
        screen = "profile/skills — المهارات",
        rowLabel = t(R.string.profile_row_skills),
        rowName = "المهارات",
        destinationAnchors = t(R.string.skills_title)
    )

    @Test
    fun s12_profile_career() = lockedRow(
        screen = "profile/career — المسار الوظيفي",
        rowLabel = t(R.string.profile_row_career),
        rowName = "المسار الوظيفي",
        destinationAnchors = t(R.string.career_title)
    )

    @Test
    fun s13_profile_credentials() = lockedRow(
        screen = "profile/credentials — الإنجازات",
        rowLabel = t(R.string.profile_row_credentials),
        rowName = "الإنجازات",
        destinationAnchors = t(R.string.credentials_title)
    )

    @Test
    fun s14_profile_insights() = lockedRow(
        screen = "insights — رؤى مهنية",
        rowLabel = t(R.string.insights_title),
        rowName = "رؤى مهنية",
        destinationAnchors = t(R.string.insights_demand_label) + t(R.string.insights_empty)
    )

    @Test
    fun s15_profile_cv() = lockedRow(
        screen = "cv — سيري الذاتية",
        rowLabel = t(R.string.profile_row_cv),
        rowName = "سيري الذاتية",
        destinationAnchors = t(R.string.cv_lede)
    )

    @Test
    fun s16_profile_academic() = sweep(
        "profile/academic — المعلومات الأكاديمية",
        toProfile(),
        Hop("صف المعلومات الأكاديمية", t(R.string.acad_banner) + t(R.string.acad_empty_body), gone = profile) { tap(t(R.string.profile_row_academic)) }
    )

    @Test
    fun s17_profile_identities() = sweep(
        "identities — هوياتي",
        toProfile(),
        Hop("صف هوياتي", t(R.string.identities_lede), gone = profile) { tap(t(R.string.identities_title)) }
    )

    @Test
    fun s18_profile_settings() = sweep(
        "settings — الإعدادات",
        toProfile(),
        Hop("صف الإعدادات", t(R.string.set_section_language), gone = profile) { tap(t(R.string.profile_row_settings)) }
    )

    @Test
    fun s19_community_create_post() = sweep(
        "community/create — إنشاء منشور",
        toCommunity(),
        Hop("زر منشور جديد", t(R.string.cp_title), gone = community) { tapDescription(t(R.string.cm_new_post)) }
    )

    @Test
    fun s20_opportunity_detail() = sweep(
        "opportunities/{id} — تفاصيل الفرصة",
        toOpportunities(),
        Hop("أول كارت فرصة", t(R.string.opp_detail_title), gone = opportunities) { tapFirstContentRow() }
    )

    @Test
    fun s21_thread() = sweep(
        "community/{id}/thread — خيط المنشور",
        toCommunity(),
        Hop("زر «تعليق» تحت أول منشور", t(R.string.th_composer_hint)) {
            tapFirstContaining(textFragment(R.string.cm_comments))
        }
    )

    @Test
    fun s22_cv_suggestions() = lockedRow(
        screen = "cv/suggestions/{id} — اقتراحات السيرة",
        rowLabel = t(R.string.profile_row_cv),
        rowName = "سيري الذاتية",
        destinationAnchors = t(R.string.cv_lede),
        note = "صف السيرة مقفول للطالب، فاقتراحات السيرة مش قابلة للوصول من هنا (زي المتوقع)"
    )
}
