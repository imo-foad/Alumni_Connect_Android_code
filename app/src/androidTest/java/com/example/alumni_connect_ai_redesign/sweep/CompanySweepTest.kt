package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الشركة: اللوحة، تبويبات الفرص/المتقدمون/الفريق/الشركة، إنشاء فرصة،
 * فتح فرصة موجودة، مراجعة متقدم، وزر الحساب في الشريط العلوي (اللي بيتضاف
 * بالباتش، فغيابه مش فشل).
 *
 * الحساب: demo.company@alumni.local.
 */
@RunWith(AndroidJUnit4::class)
class CompanySweepTest : ScreenSweepTest() {

    override val roleLabel: String = "COMPANY"
    override val loginIdentifier: String = DemoAccounts.COMPANY_EMAIL
    override val homeAnchors: List<String> get() = t(R.string.co_dash_title)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_company)

    private val dashboard get() = t(R.string.co_manage)
    private val opportunities get() = t(R.string.co_opps_title)

    override fun skipHint(): String =
        if (isShowing(t(R.string.co_create_company))) {
            "اللوحة بتعرض حالة «مفيش شركة» — الحساب محتاج شركة موثّقة الأول."
        } else {
            ""
        }

    @Test
    fun s01_dashboard() = sweepRoot("company/dashboard — لوحة الشركة")

    @Test
    fun s02_tab_opportunities() = sweep(
        "company/opportunities — تبويب الفرص",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.ctab_opportunities)) }
    )

    @Test
    fun s03_tab_applicants() = sweep(
        "company/applicants — تبويب المتقدمون",
        Hop("تبويب المتقدمون", t(R.string.co_app_hint), gone = dashboard) { tap(t(R.string.ctab_applicants)) }
    )

    @Test
    fun s04_tab_team() = sweep(
        "company/team — تبويب الفريق",
        Hop("تبويب الفريق", t(R.string.co_team_title), gone = dashboard) { tap(t(R.string.ctab_team)) }
    )

    @Test
    fun s05_tab_profile() = sweep(
        "company/profile — تبويب الشركة",
        Hop("تبويب الشركة", t(R.string.co_profile_title), gone = dashboard) { tap(t(R.string.ctab_profile)) }
    )

    @Test
    fun s06_opportunity_new() = sweep(
        "company/opportunities/new — إنشاء فرصة",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.ctab_opportunities)) },
        Hop("زر إنشاء فرصة", t(R.string.co_form_title), gone = opportunities) { tapDescription(t(R.string.co_opps_add)) }
    )

    @Test
    fun s07_opportunity_open() = sweep(
        "company/opportunities/{id}/edit — فرصة موجودة",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.ctab_opportunities)) },
        Hop(
            label = "أول صف فرصة",
            anchors = t(R.string.co_form_edit_title) + t(R.string.co_form_view_title),
            gone = opportunities
        ) { tapFirstContentRow() }
    )

    @Test
    fun s08_applicant_review() = sweep(
        "company/applicants/{id} — مراجعة متقدم",
        Hop("تبويب المتقدمون", t(R.string.co_app_hint), gone = dashboard) { tap(t(R.string.ctab_applicants)) },
        Hop("أول صف متقدم", t(R.string.co_review_title), gone = t(R.string.co_app_hint)) { tapFirstContentRow() }
    )

    @Test
    fun s09_account_actions() = sweep(
        "account/actions — شاشة الحساب (زر الشريط العلوي)",
        Hop("زر الحساب في الشريط العلوي", ACCOUNT_SCREEN_TITLE, optional = true) {
            tapDescription(ACCOUNT_BUTTON_DESCRIPTION)
        }
    )

    @Test
    fun s10_company_new() = sweep(
        "company/new — إنشاء شركة (لما الحساب مالوش شركة)",
        Hop("زر إنشاء شركة", t(R.string.co_create_title), optional = true) { tap(t(R.string.co_create_company)) }
    )

    private companion object {
        /**
         * نصّان مكتوبان حرفيًا في باتش شاشة الحساب (مش في strings.xml)، فبنطابقهم
         * زي ما هما: وصف زر الحساب في الشريط العلوي وعنوان الشاشة.
         */
        val ACCOUNT_BUTTON_DESCRIPTION = listOf("الحساب")
        val ACCOUNT_SCREEN_TITLE = listOf("تبديل الهوية")
    }
}
