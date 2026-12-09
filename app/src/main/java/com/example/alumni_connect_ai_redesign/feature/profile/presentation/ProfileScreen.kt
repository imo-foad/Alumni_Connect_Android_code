package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard
import com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary

/**
 * شاشة ٢٨ — الملف الشخصي (وحالة ٢٩: الصورة مخفية).
 *
 * العنوان وشريط التبويبات زي باقي التبويبات، والوسط كارت واحد فيه صفوف
 * الأقسام، وصف الإعدادات لوحده تحته. الصورة الرمزية بتعرض الحرف الأول،
 * ولو الصورة مخفية بتعرض أيقونة العين المشطوبة مع لافتة توضيحية.
 */
@Composable
fun ProfileScreenRoute(
    viewModel: ProfileViewModel,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenCredentials: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // تحميل عند كل دخول للشاشة: الرجوع من المهارات أو السيرة بيحدّث معاينة
    // المهارات وعدد السير في الرأس.
    LaunchedEffect(Unit) { viewModel.load() }

    ProfileScreen(
        state = state,
        onRetry = viewModel::retry,
        onOpenProfessional = onOpenProfessional,
        onOpenSkills = onOpenSkills,
        onOpenCareer = onOpenCareer,
        onOpenCv = onOpenCv,
        onOpenSettings = onOpenSettings,
        onOpenAcademic = onOpenAcademic,
        onOpenCredentials = onOpenCredentials,
        onOpenIdentities = onOpenIdentities,
        onOpenInsights = onOpenInsights,
        onSelectTab = onSelectTab
    )
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenCredentials: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenInsights: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading -> AppLoadingIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )

                state.error != null -> AppErrorView(
                    error = state.error,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center)
                )

                state.studentSummary != null -> StudentProfileContent(
                    summary = state.studentSummary,
                    dashboard = state.studentDashboard,
                    onOpenAcademic = onOpenAcademic,
                    onOpenIdentities = onOpenIdentities,
                    onOpenSettings = onOpenSettings
                )

                state.profile != null -> ProfileContent(
                    profile = state.profile,
                    onOpenProfessional = onOpenProfessional,
                    onOpenSkills = onOpenSkills,
                    onOpenCareer = onOpenCareer,
                    onOpenCv = onOpenCv,
                    onOpenSettings = onOpenSettings,
                    onOpenAcademic = onOpenAcademic,
                    onOpenCredentials = onOpenCredentials,
                    onOpenIdentities = onOpenIdentities,
                    onOpenInsights = onOpenInsights
                )
            }
        }

        AppTabBar(active = AppTab.PROFILE, onTabSelected = onSelectTab)
    }
}

@Composable
private fun ProfileContent(
    profile: GraduateProfile,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenCredentials: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenInsights: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = appString(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 31.sp
                ),
                color = palette.ink,
                modifier = Modifier.padding(top = 2.dp)
            )

            ProfileIconButton(
                icon = R.drawable.ic_gear,
                contentDescription = appString(R.string.profile_open_settings),
                onClick = onOpenSettings
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (profile.photoVisible) {
                AppAvatar(
                    initial = profile.initial,
                    size = AppDimens.avatarLargeSize
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(AppDimens.avatarLargeSize)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(palette.paperSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_visibility_off),
                        contentDescription = null,
                        tint = palette.inkQuaternary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.size(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.4.sp
                    ),
                    color = palette.ink
                )
                Text(
                    text = if (profile.graduationYear > 0) {
                        appString(
                            R.string.profile_headline,
                            profile.department,
                            profile.graduationYear
                        )
                    } else {
                        profile.department
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 1.dp)
                )

                if (profile.verified) {
                    Row(modifier = Modifier.padding(top = 6.dp)) {
                        AppChip(
                            text = appString(R.string.profile_verified),
                            showCheck = true
                        )
                    }
                }
            }
        }

        if (!profile.photoVisible) {
            AppBanner(
                text = appString(R.string.profile_photo_hidden),
                icon = R.drawable.ic_visibility_off,
                tone = AppBannerTone.QUIET,
                modifier = Modifier.padding(top = 14.dp)
            )
        }

        AppSectionLabel(
            text = appString(R.string.profile_section),
            topPadding = 20.dp
        )

        val shape = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.card)
                .border(1.dp, palette.line, shape)
                .padding(horizontal = 13.dp)
        ) {
            AppListRow(
                title = appString(R.string.profile_row_professional),
                subtitle = appString(R.string.profile_row_professional_sub),
                leading = { ProfileTile(icon = R.drawable.ic_user) },
                trailing = { ProfileChevron() },
                onClick = onOpenProfessional
            )

            AppListRow(
                title = appString(R.string.profile_row_skills),
                subtitle = profile.skillsPreview.joinToString(" · "),
                leading = { ProfileTile(icon = R.drawable.ic_star) },
                trailing = { ProfileChevron() },
                onClick = onOpenSkills
            )

            AppListRow(
                title = appString(R.string.profile_row_career),
                subtitle = appString(R.string.profile_row_career_sub),
                leading = { ProfileTile(icon = R.drawable.ic_brief) },
                trailing = { ProfileChevron() },
                onClick = onOpenCareer
            )

            // الإطار ٢٨ مش فيه صف للشهادات والدورات (تبويبان من ٣٣). الصف مضاف
            // بنفس عناصر التصميم (tile + سهم) عشان الشاشة يبقى ليها مدخل.
            AppListRow(
                title = appString(R.string.profile_row_credentials),
                subtitle = appString(R.string.profile_row_credentials_sub),
                leading = { ProfileTile(icon = R.drawable.ic_badge) },
                trailing = { ProfileChevron() },
                onClick = onOpenCredentials
            )

            // الإطار ٢٨ مش فيه صف لرؤى مهنية (٢٠)، والشاشة كانت مش موصولة
            // بحاجة خالص. الصف مضاف بنفس عناصر التصميم (tile + سهم).
            AppListRow(
                title = appString(R.string.insights_title),
                subtitle = appString(R.string.profile_row_insights_sub),
                leading = { ProfileTile(icon = R.drawable.ic_chart) },
                trailing = { ProfileChevron() },
                onClick = onOpenInsights
            )

            AppListRow(
                title = appString(R.string.profile_row_cv),
                subtitle = appString(R.string.profile_row_cv_sub),
                leading = { ProfileTile(icon = R.drawable.ic_doc) },
                trailing = {
                    AppStatusPill(
                        text = profile.cvCount.toString(),
                        tone = AppPillTone.OK
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    ProfileChevron()
                },
                onClick = onOpenCv
            )

            AppListRow(
                title = appString(R.string.profile_row_academic),
                subtitle = appString(R.string.profile_row_academic_sub),
                leading = { ProfileTile(icon = R.drawable.ic_book) },
                trailing = { ProfileChevron() },
                onClick = onOpenAcademic
            )

            // صف الهويات: التصميم مش حاططه، والشاشة (٠٨/٠٩) كانت مسجّلة في
            // الـ NavHost ومفيش أي حاجة بتوصلها. مكانه الطبيعي هنا لأن ده قسم
            // الهوية في الملف.
            AppListRow(
                title = appString(R.string.identities_title),
                subtitle = appString(R.string.profile_row_identities_sub),
                leading = { ProfileTile(icon = R.drawable.ic_shield) },
                trailing = { ProfileChevron() },
                showDivider = false,
                onClick = onOpenIdentities
            )
        }

        // صف الإعدادات بره الكارت زي المستند (`.lrow` مباشرة في `.bd`).
        AppListRow(
            title = appString(R.string.profile_row_settings),
            subtitle = appString(R.string.profile_row_settings_sub),
            leading = { ProfileTile(icon = R.drawable.ic_gear) },
            trailing = { ProfileChevron() },
            showDivider = false,
            onClick = onOpenSettings
        )
    }
}


/**
 * «ملفي» لهوية الطالب: بيانات حقيقية في الرأس (الاسم والقسم والحرف)، ولافتة أدوات
 * الملف المهني بنفس نص لوحة الطالب. المتاح للطالب فعلاً (المعلومات الأكاديمية
 * والهويات والإعدادات) بيفتح عادي، والباقي مقفول بسطر سبب لكل صف.
 */
@Composable
private fun StudentProfileContent(
    summary: StudentProfileSummary,
    dashboard: StudentDashboard?,
    onOpenAcademic: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = appString(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 31.sp
                ),
                color = palette.ink,
                modifier = Modifier.padding(top = 2.dp)
            )

            ProfileIconButton(
                icon = R.drawable.ic_gear,
                contentDescription = appString(R.string.profile_open_settings),
                onClick = onOpenSettings
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppAvatar(initial = summary.initial, size = AppDimens.avatarLargeSize)

            Spacer(modifier = Modifier.size(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.4.sp
                    ),
                    color = palette.ink
                )
                if (summary.department.isNotBlank()) {
                    Text(
                        text = summary.department,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
                Row(modifier = Modifier.padding(top = 6.dp)) {
                    AppChip(text = appString(R.string.sd_role))
                }
            }
        }

        if (dashboard != null) {
            StudentStatsRow(dashboard = dashboard)
        }

        AppBanner(
            text = appString(R.string.sd_banner_tools),
            icon = R.drawable.ic_alert,
            modifier = Modifier.padding(top = 14.dp)
        )

        AppSectionLabel(
            text = appString(R.string.profile_section),
            topPadding = 20.dp
        )

        val shape = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.card)
                .border(1.dp, palette.line, shape)
                .padding(horizontal = 13.dp)
        ) {
            AppListRow(
                title = appString(R.string.profile_row_academic),
                subtitle = appString(R.string.profile_row_academic_sub),
                leading = { ProfileTile(icon = R.drawable.ic_book) },
                trailing = { ProfileChevron() },
                onClick = onOpenAcademic
            )

            AppListRow(
                title = appString(R.string.identities_title),
                subtitle = appString(R.string.profile_row_identities_sub),
                leading = { ProfileTile(icon = R.drawable.ic_shield) },
                trailing = { ProfileChevron() },
                onClick = onOpenIdentities
            )

            StudentLockedRow(title = appString(R.string.profile_row_professional))
            StudentLockedRow(title = appString(R.string.profile_row_skills))
            StudentLockedRow(title = appString(R.string.profile_row_career))
            StudentLockedRow(title = appString(R.string.profile_row_credentials))
            StudentLockedRow(title = appString(R.string.insights_title))
            StudentLockedRow(title = appString(R.string.profile_row_cv), showDivider = false)
        }

        AppListRow(
            title = appString(R.string.profile_row_settings),
            subtitle = appString(R.string.profile_row_settings_sub),
            leading = { ProfileTile(icon = R.drawable.ic_gear) },
            trailing = { ProfileChevron() },
            showDivider = false,
            onClick = onOpenSettings
        )
    }
}

/** صف مقفول: مش بيتفتح، بأيقونة قفل وسطر سبب، وباهت شوية. */
@Composable
private fun StudentLockedRow(
    title: String,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val reason = appString(R.string.profile_locked_reason)

    AppListRow(
        title = title,
        subtitle = reason,
        modifier = Modifier.alpha(0.6f),
        leading = { ProfileTile(icon = R.drawable.ic_lock) },
        showDivider = showDivider,
        // صف مقفول لكن قابل للّمس: بيقول السبب ومبيفتحش أي شاشة خريج.
        onClick = { Toast.makeText(context, reason, Toast.LENGTH_SHORT).show() }
    )
}


/** رقمين من لوحة الطالب (نفس عناوين التبويب الرئيسي): فرص جديدة وتسجيلات التدريب. */
@Composable
private fun StudentStatsRow(dashboard: StudentDashboard) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
    ) {
        StudentStatCell(
            value = dashboard.newOpportunities.toString(),
            label = appString(R.string.sd_stat_opportunities),
            modifier = Modifier.weight(1f)
        )
        StudentStatCell(
            value = dashboard.trainingRegistrations.toString(),
            label = appString(R.string.sd_stat_registrations),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StudentStatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(modifier = modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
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
