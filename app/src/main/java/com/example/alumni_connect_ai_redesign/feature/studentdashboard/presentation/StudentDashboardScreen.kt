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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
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
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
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
    onSelectTab: (AppTab) -> Unit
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
        onSelectTab = onSelectTab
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
    onSelectTab: (AppTab) -> Unit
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
 * رأس الشاشة (`.bar`): سطر الهوية فوق، والتحية تحته، وأيقونة الإشعارات
 * والصورة الرمزية على الطرف.
 *
 * ٦٦dp حد أدنى مش ارتفاع ثابت: لو الاسم طويل والتحية بقت سطرين، الرأس بيكبر
 * بدل ما النص يطلع بره حدوده ويركب على كارت الإحصاءات اللي تحته.
 *
 * وكل نص هنا له [TextStyle] كامل بارتفاع سطر صريح — مش `fontSize` لوحده،
 * لأن ده بيورّث ارتفاع سطر bodyLarge (٢٥.٥sp) على نص ١٠.٥sp، وده اللي كان
 * بيخلي سطر الهوية يتقص من فوق.
 *
 * زر الحساب مش في التصميم (الإطار ٣٧ فيه الجرس والصورة الرمزية بس)، والوصول
 * لحساب الطالب من تبويب "ملفي" ← الإعدادات.
 */
@Composable
private fun DashboardHeader(
    dashboard: StudentDashboard?,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HeaderMinHeight)
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (dashboard != null) {
                Text(
                    text = appString(
                        R.string.sd_header,
                        appString(R.string.sd_role),
                        dashboard.department
                    ),
                    style = IdentityLineStyle,
                    color = palette.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = appString(R.string.sd_greeting, dashboard.displayName),
                    style = GreetingStyle,
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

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
            style = StatLabelStyle,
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
                        style = RowTitleStyle,
                        color = palette.ink
                    )
                    Text(
                        text = row.subtitle,
                        style = RowSubtitleStyle,
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(top = 1.dp)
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

/** ارتفاع الرأس الأدنى — `.bar{height:66px}` في مستند التصميم. */
private val HeaderMinHeight = 66.dp

/** نفس سلوك التصميم: النص بيتوسّط في سطر بارتفاع ثابت من غير قص. */
private val SdLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

/** ستايل نص كامل — العائلة والوزن وحجم النص وارتفاع السطر مع بعض. */
private fun sdStyle(
    fontSize: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight = FontWeight.Normal
): TextStyle = TextStyle(
    fontFamily = AppFontFamily.sans,
    fontWeight = weight,
    fontSize = fontSize,
    lineHeight = lineHeight,
    lineHeightStyle = SdLineHeightStyle
)

/** سطر الهوية: ١٠.٥ / ١.٥ — `.bar span` في مستند التصميم. */
private val IdentityLineStyle = sdStyle(10.5.sp, 15.75.sp)

/** التحية: ١٩ / ١.٣ — `.bar div`. */
private val GreetingStyle = sdStyle(19.sp, 25.65.sp, FontWeight.Bold)

/** وصف خانة الإحصاء: ١٠.٥ / ١.٥ — `.stats span`. */
private val StatLabelStyle = sdStyle(10.5.sp, 15.75.sp)

/** عنوان صف الاستكشاف: ١٣.٥ / ١.٤ — `.lrow .t`. */
private val RowTitleStyle = sdStyle(13.5.sp, 18.9.sp, FontWeight.SemiBold)

/** وصف صف الاستكشاف: ١١ / ١.٥ — `.lrow .s`. */
private val RowSubtitleStyle = sdStyle(11.sp, 16.5.sp)

/** صف استكشاف واحد. */
private data class ExploreRow(
    val icon: Int,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)
