package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات هيئة التدريس: اللوحة، السجل الأكاديمي (كارت السجل نفسه)، مشاريع
 * التخرج، تبويب المجتمع والفرص، وصفحة «ملفي» بصفوفها (المشاريع، الهويات،
 * الإعدادات).
 *
 * الحساب: faculty.demo01@alumni.test.
 */
@RunWith(AndroidJUnit4::class)
class FacultySweepTest : ScreenSweepTest() {

    override val roleLabel: String = "FACULTY"
    override val loginIdentifier: String = DemoAccounts.FACULTY_EMAIL
    override val homeAnchors: List<String> get() = t(R.string.fac_access_community)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_faculty)

    private val dashboard get() = t(R.string.fac_access_community)
    private val accessSection get() = t(R.string.fac_section_access)
    private val facultyProfile get() = t(R.string.identities_title)

    private fun toProfile() = Hop("تبويب ملفي", facultyProfile, gone = dashboard) { tap(t(R.string.tab_profile)) }

    @Test
    fun s01_dashboard() = sweepRoot("dashboard/faculty — لوحة هيئة التدريس")

    @Test
    fun s02_academic() = sweep(
        "faculty/academic — السجل الأكاديمي",
        Hop("كارت السجل الأكاديمي", t(R.string.fac_label_degree), gone = accessSection) {
            tap(t(R.string.fac_label_department))
        }
    )

    @Test
    fun s03_projects() = sweep(
        "faculty/projects — مشاريع التخرج",
        Hop("صف مشاريع التخرج", t(R.string.fac_projects_title), gone = accessSection) {
            tap(t(R.string.fac_access_projects))
        }
    )

    @Test
    fun s04_tab_community() = sweep(
        "community — تبويب الاجتماعي",
        Hop("تبويب الاجتماعي", t(R.string.cm_title), gone = accessSection) { tap(t(R.string.tab_community)) }
    )

    @Test
    fun s05_tab_opportunities() = sweep(
        "opportunities — تبويب الفرص",
        Hop("تبويب الفرص", t(R.string.opp_filter) + t(R.string.opp_empty_title)) { tap(t(R.string.tab_opportunities)) }
    )

    @Test
    fun s06_tab_profile() = sweep(
        "faculty/profile — ملفي",
        Hop("تبويب ملفي", facultyProfile, gone = dashboard) { tap(t(R.string.tab_profile)) }
    )

    @Test
    fun s07_profile_projects() = sweep(
        "faculty/projects — من صفحة ملفي",
        toProfile(),
        Hop("صف مشاريع التخرج", t(R.string.fac_projects_title), gone = facultyProfile) {
            tap(t(R.string.fac_access_projects))
        }
    )

    @Test
    fun s08_profile_identities() = sweep(
        "identities — هوياتي",
        toProfile(),
        Hop("صف هوياتي", t(R.string.identities_lede)) { tap(t(R.string.identities_title)) }
    )

    @Test
    fun s09_profile_settings() = sweep(
        "settings — الإعدادات",
        toProfile(),
        Hop("صف الإعدادات", t(R.string.set_section_language), gone = facultyProfile) {
            tap(t(R.string.profile_row_settings))
        }
    )
}
