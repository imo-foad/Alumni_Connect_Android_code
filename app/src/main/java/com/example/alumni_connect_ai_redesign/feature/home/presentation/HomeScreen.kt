package com.example.alumni_connect_ai_redesign.feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.activityStatusLabel
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.completionItemLabel
import com.example.alumni_connect_ai_redesign.core.localization.identityKindLabel
import com.example.alumni_connect_ai_redesign.core.localization.recommendationKindLabel
import com.example.alumni_connect_ai_redesign.domain.model.ActivityEntry
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.HomeSnapshot
import com.example.alumni_connect_ai_redesign.domain.model.ProfileCompletion
import com.example.alumni_connect_ai_redesign.domain.model.Recommendation
import com.example.alumni_connect_ai_redesign.feature.home.domain.HomeFormat
import com.example.alumni_connect_ai_redesign.feature.home.domain.MissingStyle

/** الهامش الجانبي في `.bd` — ٢٠dp. */
private val HomeGutter = 20.dp

/** نصف قطر الكروت `--r3` — ١٤dp. */
private val HomeCardRadius = 14.dp

/**
 * مسار شاشة لوحة الخريج (الإطار ٠٧).
 *
 * الشاشة بتاخد الحالة من الـ ViewModel والأفعال كـ callbacks، فمفيش تنقّل
 * أو مستودع جواها — التنقّل بيتحدد في `HomeNavigation`.
 */
@Composable
fun HomeScreenRoute(
    viewModel: HomeViewModel,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCompletion: () -> Unit,
    onOpenRecommendation: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    onOpenActivityList: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    HomeScreen(
        state = state,
        onRetry = viewModel::retry,
        onOpenNotifications = onOpenNotifications,
        onOpenProfile = onOpenProfile,
        onOpenCompletion = onOpenCompletion,
        onOpenRecommendation = onOpenRecommendation,
        onOpenActivity = onOpenActivity,
        onOpenActivityList = onOpenActivityList,
        onSelectTab = onSelectTab,
        modifier = modifier
    )
}

/**
 * لوحة الخريج: رأس فيه التحية والإشعارات والصورة، كارت اكتمال الملف
 * (غامق)، توصيات لك، وآخر نشاط، وشريط التبويبات تحت.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRetry: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCompletion: () -> Unit,
    onOpenRecommendation: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    onOpenActivityList: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            HomeHeader(
                snapshot = state.snapshot,
                onOpenNotifications = onOpenNotifications,
                onOpenProfile = onOpenProfile
            )

            Column(modifier = Modifier.padding(horizontal = HomeGutter)) {
                when {
                    state.isLoading && state.snapshot == null -> HomeLoading()
                    error != null && state.snapshot == null -> HomeError(
                        text = appString(error.messageRes()),
                        onRetry = onRetry
                    )

                    state.snapshot != null -> HomeContent(
                        snapshot = state.snapshot,
                        onOpenCompletion = onOpenCompletion,
                        onOpenRecommendation = onOpenRecommendation,
                        onOpenActivity = onOpenActivity,
                        onOpenActivityList = onOpenActivityList
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        AppTabBar(active = AppTab.HOME, onTabSelected = onSelectTab)
    }
}

/** الرأس: "خريج · نظم المعلومات" فوق، والتحية تحتها، ثم الجرس والصورة. */
@Composable
private fun HomeHeader(
    snapshot: HomeSnapshot?,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = HomeGutter, end = 16.dp, top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (snapshot != null) {
                Text(
                    text = identityKindLabel(snapshot.identityKind) + " · " + snapshot.program,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = palette.inkTertiary
                )
            }
            Text(
                text = appString(R.string.home_greeting_prefix) + (snapshot?.displayName.orEmpty()),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.7.sp
                ),
                color = palette.ink
            )
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_bell),
                contentDescription = appString(R.string.home_notifications_description),
                tint = palette.ink,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenProfile)
        ) {
            AppAvatar(
                initial = snapshot?.avatarInitial.orEmpty(),
                size = 40.dp
            )
        }
    }
}

/** جسم الشاشة بعد التحميل. */
@Composable
private fun HomeContent(
    snapshot: HomeSnapshot,
    onOpenCompletion: () -> Unit,
    onOpenRecommendation: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    onOpenActivityList: () -> Unit
) {
    val palette = LocalAppPalette.current

    CompletionCard(
        completion = snapshot.completion,
        onOpenCompletion = onOpenCompletion
    )

    AppSectionLabel(text = appString(R.string.home_recommendations_label))
    RecommendationsCard(
        recommendations = snapshot.recommendations,
        onOpenRecommendation = onOpenRecommendation
    )

    // "نشاطي" (١٤) مالهاش أي مدخل في التطبيق: كارت آخر نشاط بيفتح تفاصيل طلب
    // واحد بس. الرابط ده بيفتح القائمة كاملة، ونفس مكان عنوان القسم في الإطار ٠٧.
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppSectionLabel(
            text = appString(R.string.home_activity_label),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = appString(R.string.home_activity_see_all),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(role = Role.Button, onClick = onOpenActivityList)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }

    ActivityCard(
        activity = snapshot.latestActivity,
        onOpenActivity = onOpenActivity
    )
}

/**
 * كارت اكتمال الملف المهني — `.card.ink` في المستند.
 *
 * النسبة بحجم ٤٠dp بخط ثابت، ومسار التقدّم ٤dp، والرأس والذيل صفّان
 * متقابلان زي الإطار.
 */
@Composable
private fun CompletionCard(
    completion: ProfileCompletion,
    onOpenCompletion: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(HomeCardRadius)
    val percentFraction = (completion.percent / 100f).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.ink)
            .padding(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = appString(R.string.home_completion_label),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = AppTokens.OnInk62
            )
            AppStatusPill(
                text = missingPillText(completion),
                tone = AppPillTone.ON_DARK
            )
        }

        Spacer(modifier = Modifier.height(9.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = completion.percent.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1).sp,
                        lineHeight = 40.sp
                    ),
                    color = AppTokens.InkOnDark
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = appString(R.string.home_completion_score_suffix),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = AppTokens.OnInk50
                )
            }
        }

        Spacer(modifier = Modifier.height(11.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(AppTokens.OnInk20)
        ) {
            if (percentFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percentFraction)
                        .fillMaxHeight()
                        .background(AppTokens.BrassLight)
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = missingCaption(completion),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = AppTokens.OnInk55
            )
            Text(
                text = appString(R.string.home_completion_cta),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = AppTokens.BrassLight,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onOpenCompletion)
            )
        }
    }
}

/** "ناقص عنصران" / "مكتمل" — صياغة المثنّى زي المستند. */
@Composable
private fun missingPillText(completion: ProfileCompletion): String =
    when (HomeFormat.missingStyle(completion.missingCount)) {
        MissingStyle.NONE -> appString(R.string.home_completion_missing_none)
        MissingStyle.ONE -> appString(R.string.home_completion_missing_one)
        MissingStyle.TWO -> appString(R.string.home_completion_missing_two)
        MissingStyle.MANY -> appString(R.string.home_completion_missing_many_prefix) +
            ArabicDates.arabicDigits(completion.missingCount) +
            appString(R.string.home_completion_missing_many_suffix)
    }

/** "ينقصك: مشروع · شهادة". */
@Composable
private fun missingCaption(completion: ProfileCompletion): String {
    if (completion.missingItems.isEmpty()) return ""
    val labels = completion.missingItems.map { completionItemLabel(it) }
    val separator = appString(R.string.home_completion_missing_separator)
    return appString(R.string.home_completion_missing_prefix) + labels.joinToString(separator)
}

/** كارت "توصيات لك" — صفوف `.lrow` جوه كارت واحد. */
@Composable
private fun RecommendationsCard(
    recommendations: List<Recommendation>,
    onOpenRecommendation: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(HomeCardRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 14.dp)
    ) {
        if (recommendations.isEmpty()) {
            Text(
                text = appString(R.string.home_empty_recommendations),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = palette.inkTertiary,
                modifier = Modifier.padding(vertical = 14.dp)
            )
            return@Column
        }

        recommendations.forEachIndexed { index, recommendation ->
            val avatarBackground = recommendation.avatarTint?.let { Color(it) }
            AppListRow(
                title = recommendation.title,
                subtitle = recommendation.source + " · " +
                    recommendationKindLabel(recommendation.kind),
                leading = {
                    AppAvatar(
                        initial = recommendation.avatarInitial,
                        shape = AppAvatarShape.SQUARE,
                        background = avatarBackground
                    )
                },
                trailing = {
                    Text(
                        text = recommendation.score.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.3).sp
                        ),
                        color = AppTokens.Brass
                    )
                    Spacer(modifier = Modifier.width(11.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_left),
                        contentDescription = null,
                        tint = palette.inkQuaternary,
                        modifier = Modifier.size(15.dp)
                    )
                },
                showDivider = index != recommendations.lastIndex,
                onClick = { onOpenRecommendation(recommendation.id) }
            )
        }
    }
}

/** كارت "آخر نشاط" — عنوان ووقت وشارة حالة. */
@Composable
private fun ActivityCard(
    activity: ActivityEntry?,
    onOpenActivity: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(HomeCardRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (activity == null) {
            Text(
                text = appString(R.string.home_empty_activity),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = palette.inkTertiary
            )
            return@Column
        }

        val entry = activity

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = { onOpenActivity(entry.id) }),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = activitySubtitle(activity),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.inkTertiary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            AppStatusPill(
                text = activityStatusLabel(activity.status),
                tone = activityTone(activity.status)
            )
        }
    }
}

/** نغمة شارة حالة الطلب. */
private fun activityTone(status: ActivityStatus): AppPillTone = when (status) {
    ActivityStatus.UNDER_REVIEW -> AppPillTone.WARN
    ActivityStatus.ACCEPTED -> AppPillTone.OK
    ActivityStatus.REJECTED -> AppPillTone.BAD
}

/** "قُدّم اليوم · 4:15 م" — اليوم/أمس/تاريخ، زي الإطار ٠٧. */
@Composable
private fun activitySubtitle(activity: ActivityEntry): String {
    val now = System.currentTimeMillis()
    val prefix = when {
        HomeFormat.isToday(activity, now) -> appString(R.string.activity_submitted_today)
        HomeFormat.isYesterday(activity, now) -> appString(R.string.activity_submitted_yesterday)
        else -> appString(R.string.activity_submitted_on) + HomeFormat.latinDate(
            activity.submittedAtEpochMillis
        )
    }
    return prefix + " · " + HomeFormat.clock(activity)
}

/** حالة التحميل — سبينر في وسط المساحة. */
@Composable
private fun HomeLoading() {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = palette.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}

/** حالة الخطأ — النص المترجم وزر "إعادة المحاولة". */
@Composable
private fun HomeError(text: String, onRetry: () -> Unit) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = palette.inkSecondary
        )
        TextButton(onClick = onRetry) {
            Text(
                text = appString(R.string.home_retry),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primary
            )
        }
    }
}
