package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AdminTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStat
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatsGrid
import com.example.alumni_connect_ai_redesign.feature.account.presentation.AccountTopBarButton

/** لوحة الإدارة (٥١): أرقام المراجعة وصفوف المهام. السيرفر هو اللي بيتأكد إن الحساب أدمن. */
@Composable
fun AdminDashboardScreenRoute(
    viewModel: AdminDashboardViewModel,
    onBack: () -> Unit,
    onOpenTab: (AdminTab) -> Unit,
    onOpenJobs: () -> Unit,
    onOpenDeletions: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminDashboardScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenTab = onOpenTab,
        onOpenJobs = onOpenJobs,
        onOpenDeletions = onOpenDeletions,
        onOpenAccount = onOpenAccount
    )
}

@Composable
fun AdminDashboardScreen(
    state: AdminDashboardUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (AdminTab) -> Unit,
    onOpenJobs: () -> Unit,
    onOpenDeletions: () -> Unit,
    onOpenAccount: () -> Unit = {}
) {
    val palette = LocalAppPalette.current
    AdminScreenFrame(
        title = appString(R.string.ad_dash_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        activeTab = AdminTab.DASHBOARD,
        onSelectTab = onOpenTab,
        topTrailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppStatusPill(text = appString(R.string.ad_dash_role), tone = AppPillTone.INK)
                AccountTopBarButton(onClick = onOpenAccount)
            }
        }
    ) {
        val dashboard = state.dashboard ?: return@AdminScreenFrame
        Text(
            text = appString(R.string.ad_dash_eyebrow),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkTertiary
        )
        AppStatsGrid(
            stats = listOf(
                AppStat(dashboard.companiesToReview.toString(), appString(R.string.ad_stat_companies)),
                AppStat(dashboard.openReports.toString(), appString(R.string.ad_stat_reports)),
                AppStat(dashboard.deletionRequests.toString(), appString(R.string.ad_stat_deletions)),
                AppStat(dashboard.platformJobs.toString(), appString(R.string.ad_stat_jobs))
            )
        )

        AppSectionLabel(text = appString(R.string.ad_dash_tasks), topPadding = 6.dp)
        AdminCard {
            AppListRow(
                title = appString(R.string.ad_row_companies),
                subtitle = appString(R.string.ad_row_companies_sub),
                onClick = { onOpenTab(AdminTab.COMPANIES) },
                trailing = {
                    if (dashboard.companiesToReview > 0) {
                        AppStatusPill(text = dashboard.companiesToReview.toString(), tone = AppPillTone.WARN, showDot = false)
                    }
                }
            )
            AppListRow(
                title = appString(R.string.ad_row_identities),
                subtitle = appString(R.string.ad_row_identities_sub),
                onClick = { onOpenTab(AdminTab.IDENTITIES) }
            )
            AppListRow(
                title = appString(R.string.ad_row_moderation),
                subtitle = appString(R.string.ad_row_moderation_sub),
                onClick = { onOpenTab(AdminTab.MODERATION) },
                trailing = {
                    if (dashboard.openReports > 0) {
                        AppStatusPill(text = dashboard.openReports.toString(), tone = AppPillTone.BAD, showDot = false)
                    }
                }
            )
            AppListRow(
                title = appString(R.string.ad_row_jobs),
                subtitle = appString(R.string.ad_row_jobs_sub),
                onClick = onOpenJobs,
                showDivider = true
            )
            AppListRow(
                title = appString(R.string.ad_row_deletions),
                subtitle = appString(R.string.ad_row_deletions_sub),
                onClick = onOpenDeletions,
                showDivider = false
            )
        }
        AppBanner(text = appString(R.string.ad_dash_lock), icon = R.drawable.ic_lock)
    }
}
