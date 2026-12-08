package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile

/**
 * شاشة ٣٨ — لوحة هيئة التدريس.
 *
 * رأس فيه نوع الهوية والقسم والاسم والصورة الرمزية (من غير أيقونة إشعارات،
 * زي التصميم)، سجل أكاديمي من ثلاثة صفوف مع تلميح "بيانات تجريبية للقراءة فقط"،
 * وكارت وصول للمجتمع والفرص ومشاريع التخرج.
 *
 * السجل الأكاديمي كامل في شاشة مستقلة (مش في التصميم) — الكارت هنا بيفتحها.
 */
@Composable
fun FacultyDashboardScreenRoute(
    viewModel: FacultyDashboardViewModel,
    onOpenAcademic: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FacultyDashboardScreen(
        state = state,
        onRetry = viewModel::retry,
        onOpenAcademic = onOpenAcademic,
        onOpenProjects = onOpenProjects,
        onOpenCommunity = onOpenCommunity,
        onOpenOpportunities = onOpenOpportunities,
        onOpenProfile = onOpenProfile,
        onSelectTab = onSelectTab
    )
}

@Composable
fun FacultyDashboardScreen(
    state: FacultyDashboardUiState,
    onRetry: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val profile = state.profile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        FacultyHeader(
            profile = profile,
            onOpenProfile = onOpenProfile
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

            state.isEmpty -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppEmptyState(
                    icon = R.drawable.ic_book,
                    title = appString(R.string.fac_record_empty_title),
                    body = appString(R.string.fac_record_empty_body)
                )
            }

            profile != null -> FacultyDashboardContent(
                profile = profile,
                onOpenAcademic = onOpenAcademic,
                onOpenProjects = onOpenProjects,
                onOpenCommunity = onOpenCommunity,
                onOpenOpportunities = onOpenOpportunities
            )

            else -> Box(modifier = Modifier.weight(1f))
        }

        AppTabBar(
            active = AppTab.HOME,
            onTabSelected = onSelectTab
        )
    }
}

/** رأس الشاشة (`.bar` بارتفاع ٦٦dp) — نفس رأس لوحة الطالب بس من غير الجرس. */
@Composable
private fun FacultyHeader(
    profile: FacultyProfile?,
    onOpenProfile: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .padding(top = 6.dp, start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (profile != null) {
                Text(
                    text = appString(
                        R.string.sd_header,
                        appString(R.string.fac_role),
                        profile.department
                    ),
                    fontSize = 10.5.sp,
                    color = palette.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = appString(R.string.fac_greeting, profile.displayName),
                    fontSize = 19.sp,
                    lineHeight = 24.7.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (profile != null) {
            AppAvatar(
                initial = profile.initial,
                size = AppDimens.avatarSize,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenProfile)
            )
        }
    }
}

@Composable
private fun ColumnScope.FacultyDashboardContent(
    profile: FacultyProfile,
    onOpenAcademic: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenOpportunities: () -> Unit
) {
    val palette = LocalAppPalette.current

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
        AppSectionLabel(
            text = appString(R.string.fac_section_record),
            topPadding = 2.dp,
            bottomPadding = 8.dp
        )

        FacultyValueCard(
            rows = listOf(
                FacultyValue(
                    label = appString(R.string.fac_label_department),
                    value = profile.department
                ),
                FacultyValue(
                    label = appString(R.string.fac_label_specialization),
                    value = profile.specialization
                ),
                FacultyValue(
                    label = appString(R.string.fac_label_title),
                    value = profile.academicTitle.label()
                )
            ),
            onClick = onOpenAcademic
        )

        Text(
            text = appString(R.string.fac_record_hint),
            fontSize = 10.5.sp,
            lineHeight = 16.8.sp,
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 4.dp)
        )

        AppSectionLabel(
            text = appString(R.string.fac_section_access),
            topPadding = 14.dp,
            bottomPadding = 8.dp
        )

        FacultyAccessCard(
            rows = listOf(
                FacultyAccess(
                    icon = R.drawable.ic_users,
                    title = appString(R.string.fac_access_community),
                    subtitle = appString(R.string.fac_access_community_sub),
                    onClick = onOpenCommunity
                ),
                FacultyAccess(
                    icon = R.drawable.ic_brief,
                    title = appString(R.string.fac_access_opportunities),
                    subtitle = appString(R.string.fac_access_opportunities_sub),
                    onClick = onOpenOpportunities
                ),
                FacultyAccess(
                    icon = R.drawable.ic_book,
                    title = appString(R.string.fac_access_projects),
                    subtitle = appString(R.string.fac_access_projects_sub),
                    onClick = onOpenProjects
                )
            )
        )
    }
}
