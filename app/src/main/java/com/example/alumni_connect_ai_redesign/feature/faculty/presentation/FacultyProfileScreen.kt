package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile

/**
 * صفحة "ملفي" لهيئة التدريس (مش في التصميم — بنفس لغة اللوحة).
 *
 * ملف الخريج مش متاح لحساب هيئة تدريس، فالصفحة دي بتعرض بيانات الهيئة نفسها
 * (القسم والتخصص والرتبة) ووصول سريع للمشاريع والهويات.
 */
@Composable
fun FacultyProfileScreenRoute(
    viewModel: FacultyDashboardViewModel,
    onOpenAcademic: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FacultyProfileScreen(
        state = state,
        onRetry = viewModel::retry,
        onOpenAcademic = onOpenAcademic,
        onOpenProjects = onOpenProjects,
        onOpenIdentities = onOpenIdentities,
        onOpenSettings = onOpenSettings,
        onSelectTab = onSelectTab
    )
}

@Composable
fun FacultyProfileScreen(
    state: FacultyDashboardUiState,
    onRetry: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenSettings: () -> Unit,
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

            profile != null -> FacultyProfileContent(
                profile = profile,
                onOpenAcademic = onOpenAcademic,
                onOpenProjects = onOpenProjects,
                onOpenIdentities = onOpenIdentities,
                onOpenSettings = onOpenSettings
            )

            else -> Box(modifier = Modifier.weight(1f))
        }

        AppTabBar(
            active = AppTab.PROFILE,
            onTabSelected = onSelectTab
        )
    }
}

@Composable
private fun ColumnScope.FacultyProfileContent(
    profile: FacultyProfile,
    onOpenAcademic: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenSettings: () -> Unit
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppAvatar(initial = profile.initial, size = 56.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName,
                    fontSize = 18.sp,
                    lineHeight = 23.4.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Text(
                    text = appString(
                        R.string.sd_header,
                        appString(R.string.fac_role),
                        profile.department
                    ),
                    fontSize = 10.5.sp,
                    color = palette.inkTertiary
                )
            }
        }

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

        AppSectionLabel(
            text = appString(R.string.fac_section_access),
            topPadding = 14.dp,
            bottomPadding = 8.dp
        )

        FacultyAccessCard(
            rows = listOf(
                FacultyAccess(
                    icon = R.drawable.ic_book,
                    title = appString(R.string.fac_access_projects),
                    subtitle = appString(R.string.fac_access_projects_sub),
                    onClick = onOpenProjects
                ),
                FacultyAccess(
                    icon = R.drawable.ic_user,
                    title = appString(R.string.identities_title),
                    subtitle = appString(R.string.profile_row_identities_sub),
                    onClick = onOpenIdentities
                ),
                FacultyAccess(
                    icon = R.drawable.ic_gear,
                    title = appString(R.string.profile_row_settings),
                    subtitle = appString(R.string.fac_access_settings_sub),
                    onClick = onOpenSettings
                )
            )
        )
    }
}
