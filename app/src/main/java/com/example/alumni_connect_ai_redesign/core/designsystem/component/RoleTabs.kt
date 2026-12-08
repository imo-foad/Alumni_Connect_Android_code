package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.alumni_connect_ai_redesign.R

/** تبويب في مجموعة دور (شركة/إدارة) — أيقونة ونص بس. */
interface RoleTab {
    @get:DrawableRes
    val icon: Int

    @get:StringRes
    val label: Int
}

/**
 * مجموعات التبويبات غير مجموعة الطالب — منقولة حرفيًا من `NAVS` في مستند
 * التصميم (`design.html` في جذر المشروع): الترتيب والأيقونات والنصوص زي ما هي.
 *
 * - `company`: الرئيسية، الفرص، المتقدمون، الفريق، الشركة (كل إطارات الشركة ٣٩-٥٠
 *   بتستخدمها، حتى إطار ٤٤ للمشاهد).
 * - `company3`: الرئيسية، الفرص، المتقدمون ([CompanyLimitedTab]). معرّفة في
 *   المستند، بس مفيش إطار فيه بيستخدمها، فمفيش شاشة بتعرضها.
 * - `admin`: الرئيسية، الشركات، الإشراف، الهويات، الصلاحيات.
 *
 * المسار لكل تبويب بيتحدد في مكان واحد (`companyRouteFor` و`adminRouteFor`).
 */
enum class CompanyTab(
    override val icon: Int,
    override val label: Int
) : RoleTab {
    DASHBOARD(R.drawable.ic_home, R.string.ctab_dashboard),
    OPPORTUNITIES(R.drawable.ic_brief, R.string.ctab_opportunities),
    APPLICANTS(R.drawable.ic_inbox, R.string.ctab_applicants),
    TEAM(R.drawable.ic_users, R.string.ctab_team),
    PROFILE(R.drawable.ic_building, R.string.ctab_profile)
}

/** `company3` في التصميم. */
enum class CompanyLimitedTab(
    override val icon: Int,
    override val label: Int
) : RoleTab {
    DASHBOARD(R.drawable.ic_home, R.string.ctab_dashboard),
    OPPORTUNITIES(R.drawable.ic_brief, R.string.ctab_opportunities),
    APPLICANTS(R.drawable.ic_inbox, R.string.ctab_applicants)
}

enum class AdminTab(
    override val icon: Int,
    override val label: Int
) : RoleTab {
    DASHBOARD(R.drawable.ic_home, R.string.atab_dashboard),
    COMPANIES(R.drawable.ic_building, R.string.atab_companies),
    MODERATION(R.drawable.ic_shield, R.string.atab_moderation),
    IDENTITIES(R.drawable.ic_id, R.string.atab_identities),
    PERMISSIONS(R.drawable.ic_lock, R.string.atab_permissions)
}
