package com.example.alumni_connect_ai_redesign.feature.studentdashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.feature.account.presentation.AccountTopBarButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTextStyles
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard

/**
 * شاشة ٣٧ — لوحة الطالب.
 *
 * المسار المختلف لهوية الطالب: رأس فيه نوع الهوية والقسم والاسم وأيقونة
 * الإشعارات والصورة الرمزية، كارت إحصاءات بعمودين، صفوف استكشاف، ولافتة
 * إن أدوات الملف المهني مش متاحة لهوية الطالب. شريط التبويبات زي أي تبويب تاني.
 */
@Composable
fun StudentDashboardScreenRoute(
    viewModel: StudentDashboardViewModel,
    onOpenNotifications: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenAccount: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StudentDashboardScreen(
        state = state,
        onRetry = viewModel::retry,
        onOpenNotifications = onOpenNotifications,
        onOpenOpportunities = onOpenOpportunities,
        onOpenPrograms = onOpenPrograms,
        onOpenAcademic = onOpenAcademic,
        onOpenProfile = onOpenProfile,
        onSelectTab = onSelectTab,
        onOpenAccount = onOpenAccount
    )
}

@Composable
fun StudentDashboardScreen(
    state: StudentDashboardUiState,
    onRetry: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenAccount: () -> Unit = {}
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val dashboard = state.dashboard

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        DashboardHeader(
            dashboard = dashboard,
            onOpenNotifications = onOpenNotifications,
            onOpenProfile = onOpenProfile,
            onOpenAccount = onOpenAccount
        )

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            dashboard != null -> DashboardContent(
                dashboard = dashboard,
                onOpenOpportunities = onOpenOpportunities,
                onOpenPrograms = onOpenPrograms,
                onOpenAcademic = onOpenAcademic
            )

            else -> Box(modifier = Modifier.weight(1f))
        }

        AppTabBar(
            active = AppTab.HOME,
            onTabSelected = onSelectTab
        )
    }
}

/**
 * رأس الشاشة (`.bar` بارتفاع ٦٦dp): سطر الهوية فوق، والتحية تحته، وأيقونة
 * الإشعارات والصورة الرمزية على الطرف.
 */
@Composable
private fun DashboardHeader(
    dashboard: StudentDashboard?,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .padding(top = 6.dp, start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (dashboard != null) {
                Text(
                    text = appString(
                        R.string.sd_header,
                        appString(R.string.sd_role),
                        dashboard.department
                    ),
                    fontSize = 10.5.sp,
                    color = palette.inkTertiary
                )
                Text(
                    text = appString(R.string.sd_greeting, dashboard.displayName),
                    fontSize = 19.sp,
                    lineHeight = 24.7.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }
        }

        AccountTopBarButton(onClick = onOpenAccount)

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bell),
                contentDescription = appString(R.string.ntf_title),
                tint = palette.ink,
                modifier = Modifier.size(AppDimens.topBarIconSize)
            )
        }

        if (dashboard != null) {
            AppAvatar(
                initial = dashboard.initial,
                size = AppDimens.avatarSize,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenProfile)
            )
        }
    }
}

@Composable
private fun ColumnScope.DashboardContent(
    dashboard: StudentDashboard,
    onOpenOpportunities: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenAcademic: () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                bottom = AppSpacing.lg
            )
    ) {
        StatsGrid(dashboard = dashboard)

        AppSectionLabel(
            text = appString(R.string.sd_section_explore),
            topPadding = 16.dp,
            bottomPadding = 8.dp
        )

        ExploreCard(
            onOpenOpportunities = onOpenOpportunities,
            onOpenPrograms = onOpenPrograms,
            onOpenAcademic = onOpenAcademic
        )

        if (dashboard.careerToolsLocked) {
            AppBanner(
                text = appString(R.string.sd_banner_tools),
                icon = R.drawable.ic_alert,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

/**
 * `.stats`: شبكة عمودين بفواصل ١dp بلون `--line`، كل خلية رقم أحادي ٢١dp
 * وسطر وصف ١٠.٥dp.
 */
@Composable
private fun StatsGrid(dashboard: StudentDashboard) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(palette.line)
            .border(width = 1.dp, color = palette.line, shape = shape)
    ) {
        StatCell(
            value = dashboard.newOpportunities.toString(),
            label = appString(R.string.sd_stat_opportunities),
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.line)
        )
        StatCell(
            value = dashboard.trainingRegistrations.toString(),
            label = appString(R.string.sd_stat_registrations),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = modifier
            .background(palette.card)
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Text(
            text = value,
            style = AppTextStyles.stat,
            color = palette.ink
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

/** كارت الاستكشاف: ثلاث صفوف، كل واحد بمربّع أيقونة ٣٦dp وسهم. */
@Composable
private fun ExploreCard(
    onOpenOpportunities: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenAcademic: () -> Unit
) {
    val palette = LocalAppPalette.current
    val rows = listOf(
        ExploreRow(
            icon = R.drawable.ic_brief,
            title = appString(R.string.sd_row_jobs),
            subtitle = appString(R.string.sd_row_jobs_sub),
            onClick = onOpenOpportunities
        ),
        ExploreRow(
            icon = R.drawable.ic_book,
            title = appString(R.string.sd_row_programs),
            subtitle = appString(R.string.sd_row_programs_sub),
            onClick = onOpenPrograms
        ),
        ExploreRow(
            icon = R.drawable.ic_book,
            title = appString(R.string.sd_row_academic),
            subtitle = appString(R.string.sd_row_academic_sub),
            onClick = onOpenAcademic
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = palette.card, shape = RoundedCornerShape(14.dp))
            .border(width = 1.dp, color = palette.line, shape = RoundedCornerShape(14.dp))
            .padding(horizontal = 13.dp)
    ) {
        rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = row.onClick)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.card)
                        .border(
                            width = 1.dp,
                            color = palette.line,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(row.icon),
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.title,
                        fontSize = 13.5.sp,
                        lineHeight = 18.9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink
                    )
                    Text(
                        text = row.subtitle,
                        fontSize = 11.sp,
                        lineHeight = 16.5.sp,
                        color = palette.inkTertiary
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = palette.inkQuaternary,
                    modifier = Modifier.size(AppDimens.chevronSize)
                )
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)
            }
        }
    }
}

/** صف استكشاف واحد. */
private data class ExploreRow(
    val icon: Int,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)
