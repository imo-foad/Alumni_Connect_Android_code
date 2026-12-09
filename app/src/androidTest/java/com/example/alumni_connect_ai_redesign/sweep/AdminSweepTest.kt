package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الإدارة: اللوحة، تبويبات الشركات/الإشراف/الهويات/الصلاحيات،
 * وظائف المنصة (قائمة + نموذج جديد + تعديل مسودة)، طلبات حذف الحساب، نقل
 * الملكية (مالك ومنشئ)، وزر الحساب في الشريط العلوي (من الباتش).
 *
 * الحساب: 12125550130 — لازم يكون في private.platform_admins.
 */
@RunWith(AndroidJUnit4::class)
class AdminSweepTest : ScreenSweepTest() {

    override val roleLabel: String = "ADMIN"
    override val loginIdentifier: String = DemoAccounts.ADMIN_PHONE
    override val homeAnchors: List<String> get() = t(R.string.ad_dash_title)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_admin)

    private val dashboard get() = t(R.string.ad_dash_lock)
    private val permissions get() = t(R.string.ad_perm_title)
    private val jobs get() = t(R.string.ad_jobs_title)

    private fun toPermissions() = Hop("تبويب الصلاحيات", permissions, gone = dashboard) {
        tap(t(R.string.atab_permissions))
    }

    private fun toJobs() = Hop("صف وظائف المنصة", jobs, gone = dashboard) { tap(t(R.string.ad_row_jobs)) }

    @Test
    fun s01_dashboard() = sweepRoot("admin/dashboard — لوحة الإدارة")

    @Test
    fun s02_tab_companies() = sweep(
        "admin/companies — تبويب الشركات",
        Hop("تبويب الشركات", t(R.string.ad_co_title), gone = dashboard) { tap(t(R.string.atab_companies)) }
    )

    @Test
    fun s03_tab_moderation() = sweep(
        "admin/moderation — تبويب الإشراف",
        Hop("تبويب الإشراف", t(R.string.ad_mod_title), gone = dashboard) { tap(t(R.string.atab_moderation)) }
    )

    @Test
    fun s04_tab_identities() = sweep(
        "admin/identities — تبويب الهويات",
        Hop("تبويب الهويات", t(R.string.ad_id_title), gone = dashboard) { tap(t(R.string.atab_identities)) }
    )

    @Test
    fun s05_tab_permissions() = sweep(
        "admin/permissions — تبويب الصلاحيات",
        Hop("تبويب الصلاحيات", permissions, gone = dashboard) { tap(t(R.string.atab_permissions)) }
    )

    @Test
    fun s06_jobs() = sweep(
        "admin/jobs — وظائف المنصة",
        Hop("صف وظائف المنصة", jobs, gone = dashboard) { tap(t(R.string.ad_row_jobs)) }
    )

    @Test
    fun s07_deletions() = sweep(
        "admin/deletions — طلبات حذف الحساب",
        Hop("صف طلبات الحذف", t(R.string.ad_del_title), gone = dashboard) { tap(t(R.string.ad_row_deletions)) }
    )

    @Test
    fun s08_job_new() = sweep(
        "admin/jobs/new — وظيفة منصة جديدة",
        toJobs(),
        Hop("زر «وظيفة جديدة»", t(R.string.ad_jobform_new_title), gone = jobs) { tap(t(R.string.ad_jobs_new)) }
    )

    @Test
    fun s09_job_edit() = sweep(
        "admin/jobs/{id}/edit — تعديل مسودة",
        toJobs(),
        Hop("أول صف وظيفة ثم «تعديل المسودة»", t(R.string.ad_jobform_edit_title), gone = jobs) {
            tapFirstContentRow() && run { pause(); tap(t(R.string.ad_jobs_edit)) }
        }
    )

    @Test
    fun s10_ownership_owner() = sweep(
        "admin/ownership/OWNER — نقل مالك الشركة",
        toPermissions(),
        Hop("صف نقل مالك الشركة", t(R.string.ad_own_company_id), gone = permissions) {
            tap(t(R.string.ad_own_owner))
        }
    )

    @Test
    fun s11_ownership_creator() = sweep(
        "admin/ownership/CREATOR — نقل منشئ الشركة",
        toPermissions(),
        Hop("صف نقل منشئ الشركة", t(R.string.ad_own_company_id), gone = permissions) {
            tap(t(R.string.ad_own_creator))
        }
    )

    @Test
    fun s12_account_actions() = sweep(
        "account/actions — شاشة الحساب (زر الشريط العلوي)",
        Hop("زر الحساب في الشريط العلوي", listOf("تبديل الهوية"), optional = true) {
            tapDescription(listOf("الحساب"))
        }
    )
}
