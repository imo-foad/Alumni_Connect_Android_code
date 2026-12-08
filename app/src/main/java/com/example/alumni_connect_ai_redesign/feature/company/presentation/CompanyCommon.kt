package com.example.alumni_connect_ai_redesign.feature.company.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.RoleTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import kotlinx.coroutines.flow.Flow

/**
 * هيكل مشترك لشاشات الشركة: شريط علوي (برجوع أو إغلاق وإجراء اختياري)، حالة
 * تحميل/خطأ، محتوى بيتحرك، وشريط إجراءات سفلي ([bottomBar]) أو شريط تبويبات
 * الشركة لو [activeTab] مش null. شاشات النماذج (٤١ و٤٦ و٤٧ و٥٠) من غير تبويبات.
 */
@Composable
fun CompanyScreenFrame(
    title: String,
    onBack: () -> Unit,
    isLoading: Boolean,
    error: AppError?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    activeTab: CompanyTab? = null,
    onSelectTab: (CompanyTab) -> Unit = {},
    backIcon: Int = R.drawable.ic_chevron_right,
    topTrailing: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val hasBottomChrome = activeTab != null || bottomBar != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = title,
            onBack = onBack,
            backDescription = appString(
                if (backIcon == R.drawable.ic_close) R.string.co_cancel else R.string.action_back
            ),
            backIcon = backIcon,
            trailing = topTrailing
        )

        when {
            isLoading -> Box(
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

            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = AppSpacing.screenGutter,
                        end = AppSpacing.screenGutter,
                        top = AppSpacing.sm,
                        bottom = AppSpacing.lg
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }

        if (bottomBar != null) {
            Box(modifier = Modifier.background(palette.card).screenBottomInset()) { bottomBar() }
        }
        if (activeTab != null) {
            RoleTabBar(
                tabs = CompanyTab.entries,
                active = activeTab,
                onTabSelected = onSelectTab
            )
        }
        if (!hasBottomChrome) {
            Box(modifier = Modifier.screenBottomInset())
        }
    }
}

/** كارت الشركة (`.card`): أبيض بحد ١dp وحواف ١٤dp. [padding] بصفر لقوائم الصفوف. */
@Composable
fun CompanyCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 13,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(palette.card, shape)
        .border(width = 1.dp, color = palette.line, shape = shape)

    Column(
        modifier = (if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base)
            .padding(horizontal = horizontalPadding.dp),
        content = content
    )
}

/** نص تلميح صغير تحت المحتوى (`.hint`). */
@Composable
fun CompanyHint(text: String, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        color = palette.inkTertiary,
        modifier = modifier.fillMaxWidth()
    )
}

/** عنوان قسم صغير (`.lbl`). */
@Composable
fun CompanySectionTitle(text: String) {
    val palette = LocalAppPalette.current
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.inkTertiary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

/** جمع أحداث لمرة واحدة بلغة المستخدم: الـlambda عادية مش `@Composable`. */
@Composable
fun <E> CompanyEvents(events: Flow<E>, onEvent: suspend (E, (Int) -> Unit) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(events, context) {
        events.collect { event ->
            onEvent(event) { resId ->
                Toast.makeText(context, plainString(context, resId), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun CompanyVerification.tone(): AppPillTone = when (this) {
    CompanyVerification.VERIFIED -> AppPillTone.OK
    CompanyVerification.PENDING -> AppPillTone.WARN
    CompanyVerification.REJECTED -> AppPillTone.BAD
    CompanyVerification.SUSPENDED -> AppPillTone.BAD
}

@Composable
fun CompanyRole.label(): String = appString(
    when (this) {
        CompanyRole.OWNER -> R.string.co_role_owner
        CompanyRole.RECRUITER -> R.string.co_role_recruiter
        CompanyRole.VIEWER -> R.string.co_role_viewer
    }
)

/** لون الشارة لدور العضو (إطار ٤٣): OWNER غامق، RECRUITER معلومة، VIEWER محايد. */
fun CompanyRole.tone(): AppPillTone = when (this) {
    CompanyRole.OWNER -> AppPillTone.INK
    CompanyRole.RECRUITER -> AppPillTone.INFO
    CompanyRole.VIEWER -> AppPillTone.NEUTRAL
}

@Composable
fun CompanyOpportunityStatus.label(): String = appString(
    when (this) {
        CompanyOpportunityStatus.DRAFT -> R.string.co_filter_draft
        CompanyOpportunityStatus.PUBLISHED -> R.string.co_filter_published
        CompanyOpportunityStatus.CLOSED -> R.string.co_filter_closed
    }
)

fun CompanyOpportunityStatus.tone(): AppPillTone = when (this) {
    CompanyOpportunityStatus.DRAFT -> AppPillTone.INFO
    CompanyOpportunityStatus.PUBLISHED -> AppPillTone.OK
    CompanyOpportunityStatus.CLOSED -> AppPillTone.NEUTRAL
}

@Composable
fun ApplicantStatus.label(): String = appString(
    when (this) {
        ApplicantStatus.NEW -> R.string.co_st_new
        ApplicantStatus.REVIEW -> R.string.co_st_review
        ApplicantStatus.SHORTLISTED -> R.string.co_st_shortlisted
        ApplicantStatus.INTERVIEW -> R.string.co_st_interview
        ApplicantStatus.ACCEPTED -> R.string.co_st_accepted
        ApplicantStatus.REJECTED -> R.string.co_st_rejected
    }
)

/** ألوان الشارات من إطار ٤٨: جديد محايد، مراجعة تحذير، مختصرة معلومة، مقابلة نجاح. */
fun ApplicantStatus.tone(): AppPillTone = when (this) {
    ApplicantStatus.NEW -> AppPillTone.NEUTRAL
    ApplicantStatus.REVIEW -> AppPillTone.WARN
    ApplicantStatus.SHORTLISTED -> AppPillTone.INFO
    ApplicantStatus.INTERVIEW -> AppPillTone.OK
    ApplicantStatus.ACCEPTED -> AppPillTone.OK
    ApplicantStatus.REJECTED -> AppPillTone.BAD
}

/**
 * عمر الطلب كنص زي إطار ٤٨: صفر = "تم الإرسال"، ١ = "أمس"، ٢-٦ = "منذ N أيام"،
 * ٧-١٣ = "منذ أسبوع"، وبعدها "منذ N أسابيع".
 */
@Composable
fun ageLabel(ageDays: Int): String = when {
    ageDays <= 0 -> appString(R.string.co_age_sent)
    ageDays == 1 -> appString(R.string.co_age_yesterday)
    ageDays < 7 -> appString(R.string.co_age_days, ageDays)
    ageDays < 14 -> appString(R.string.co_age_week)
    else -> appString(R.string.co_age_weeks, ageDays / 7)
}
