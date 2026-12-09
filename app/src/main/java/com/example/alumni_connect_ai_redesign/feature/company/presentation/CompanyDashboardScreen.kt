package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStat
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatEmphasis
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatsGrid
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDashboard
import com.example.alumni_connect_ai_redesign.feature.account.presentation.AccountTopBarButton

/** لوحة الشركة (٣٩ موثّقة، ٤٠ غير موثّقة والنشر مقفول). */
@Composable
fun CompanyDashboardScreenRoute(
    viewModel: CompanyDashboardViewModel,
    onBack: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onCreateCompany: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyDashboardScreen(state, onBack, viewModel::retry, onOpenTab, onCreateCompany,
        onOpenAccount = onOpenAccount)
}

@Composable
fun CompanyDashboardScreen(
    state: CompanyDashboardUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onCreateCompany: () -> Unit,
    onOpenAccount: () -> Unit = {}
) {
    CompanyScreenFrame(
        title = appString(R.string.co_dash_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        activeTab = if (state.hasNoCompany) null else CompanyTab.DASHBOARD,
        onSelectTab = onOpenTab,
        topTrailing = { AccountTopBarButton(onClick = onOpenAccount) }
    ) {
        if (state.hasNoCompany) {
            AppEmptyState(
                icon = R.drawable.ic_building,
                title = appString(R.string.co_no_company_title),
                body = appString(R.string.co_no_company_body)
            )
            AppButton(
                text = appString(R.string.co_create_company),
                onClick = onCreateCompany,
                fillMaxWidth = true
            )
            return@CompanyScreenFrame
        }
        val dashboard = state.dashboard ?: return@CompanyScreenFrame
        DashboardContent(dashboard, onOpenTab)
    }
}

@Composable
private fun DashboardContent(dashboard: CompanyDashboard, onOpenTab: (CompanyTab) -> Unit) {
    val palette = LocalAppPalette.current
    val profile = dashboard.profile
    val stats = dashboard.stats
    val verified = profile.verification.canPublish

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        AppAvatar(initial = profile.initial, size = 48.dp, shape = AppAvatarShape.SQUARE)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = profile.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
            Text(
                text = appString(
                    if (verified) R.string.co_role_line_verified else R.string.co_role_line_unverified,
                    profile.role.label()
                ),
                fontSize = 11.5.sp,
                color = palette.inkTertiary
            )
        }
        AppStatusPill(text = profile.verification.name, tone = profile.verification.tone())
    }

    if (!verified) {
        AppBanner(text = appString(R.string.co_publish_locked), icon = R.drawable.ic_clock)
    }

    AppStatsGrid(
        stats = listOf(
            AppStat(
                value = stats.publishedCount.toString(),
                label = appString(R.string.co_stat_published),
                emphasis = if (stats.publishedCount == 0) AppStatEmphasis.MUTED else AppStatEmphasis.NORMAL
            ),
            AppStat(stats.draftCount.toString(), appString(R.string.co_stat_drafts)),
            AppStat(stats.teamCount.toString(), appString(R.string.co_stat_team)),
            AppStat(stats.newApplicants.toString(), appString(R.string.co_stat_new), AppStatEmphasis.BRASS)
        )
    )

    AppSectionLabel(text = appString(R.string.co_manage), topPadding = 6.dp)
    CompanyCard {
        val oppsSubtitle = when {
            verified -> appString(R.string.co_row_opps_sub)
            stats.draftCount == 1 -> appString(R.string.co_row_opps_drafts_one)
            else -> appString(R.string.co_row_opps_drafts_many, stats.draftCount)
        }
        ManageRow(
            title = appString(R.string.co_row_opps),
            subtitle = oppsSubtitle,
            pill = if (verified) stats.publishedCount.toString() else null,
            pillTone = AppPillTone.NEUTRAL,
            onClick = { onOpenTab(CompanyTab.OPPORTUNITIES) },
            showDivider = true
        )
        if (verified) {
            ManageRow(
                title = appString(R.string.co_row_applicants),
                subtitle = appString(R.string.co_row_applicants_sub),
                pill = stats.newApplicants.toString(),
                pillTone = AppPillTone.WARN,
                onClick = { onOpenTab(CompanyTab.APPLICANTS) },
                showDivider = true
            )
            ManageRow(
                title = appString(R.string.co_row_team),
                subtitle = appString(R.string.co_row_team_sub),
                pill = null,
                pillTone = AppPillTone.NEUTRAL,
                onClick = { onOpenTab(CompanyTab.TEAM) },
                showDivider = true
            )
        }
        ManageRow(
            title = appString(R.string.co_row_profile),
            subtitle = appString(R.string.co_row_profile_sub),
            pill = if (verified) null else appString(R.string.co_required),
            pillTone = AppPillTone.WARN,
            onClick = { onOpenTab(CompanyTab.PROFILE) },
            showDivider = false
        )
    }
}

@Composable
private fun ManageRow(
    title: String,
    subtitle: String,
    pill: String?,
    pillTone: AppPillTone,
    onClick: () -> Unit,
    showDivider: Boolean
) {
    val palette = LocalAppPalette.current
    AppListRow(
        title = title,
        subtitle = subtitle,
        showDivider = showDivider,
        onClick = onClick,
        trailing = {
            if (pill != null) {
                AppStatusPill(text = pill, tone = pillTone, showDot = false)
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_left),
                contentDescription = null,
                tint = palette.inkQuaternary,
                modifier = Modifier.padding(start = 6.dp).size(16.dp)
            )
        }
    )
}
