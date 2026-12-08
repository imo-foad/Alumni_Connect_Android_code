package com.example.alumni_connect_ai_redesign.feature.activity.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStrip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStripItem
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.ActivityAvatarTone
import com.example.alumni_connect_ai_redesign.domain.model.ActivityList
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecord
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecordStatus
import com.example.alumni_connect_ai_redesign.feature.activity.domain.ActivityFormat
import com.example.alumni_connect_ai_redesign.feature.activity.domain.SinceStyle

/**
 * تبويبات النص (`.tabs`) — بترسم بـ [AppTabStrip] المشترك عشان تتصلّح مرة واحدة.
 */
@Composable
internal fun ActivityTabs(
    selected: ActivityList,
    onSelect: (ActivityList) -> Unit,
    modifier: Modifier = Modifier
) {
    AppTabStrip(
        items = ActivityList.entries.map { list ->
            AppTabStripItem(
                label = listLabel(list),
                selected = list == selected,
                onClick = { onSelect(list) }
            )
        },
        modifier = modifier,
        fontSize = 12.5.sp,
        itemSpacing = 20.dp,
        labelBottomPadding = 9.dp
    )
}

/** سطر نشاط واحد: حرف الجهة، المسمى، "الجهة · منذ ..."، وشارة الحالة. */
@Composable
internal fun ActivityRow(
    record: ActivityRecord,
    onClick: (() -> Unit)?,
    showDivider: Boolean
) {
    AppListRow(
        title = record.title,
        subtitle = record.organizationName + " · " + sinceLabel(record.sinceEpochMillis),
        leading = {
            AppAvatar(
                initial = record.organizationInitial,
                size = 40.dp,
                shape = AppAvatarShape.SQUARE,
                background = avatarBackground(record.avatarTone)
            )
        },
        trailing = {
            AppStatusPill(
                text = statusLabel(record.status),
                tone = statusTone(record.status)
            )
        },
        showDivider = showDivider,
        onClick = onClick
    )
}

@Composable
internal fun listLabel(list: ActivityList): String = appString(
    when (list) {
        ActivityList.APPLICATIONS -> R.string.activity_tab_applications
        ActivityList.REGISTRATIONS -> R.string.activity_tab_registrations
        ActivityList.SAVED -> R.string.activity_tab_saved
    }
)

@Composable
internal fun statusLabel(status: ActivityRecordStatus): String = appString(
    when (status) {
        ActivityRecordStatus.UNDER_REVIEW -> R.string.activity_status_under_review
        ActivityRecordStatus.SHORTLISTED -> R.string.activity_status_shortlisted
        ActivityRecordStatus.INTERVIEW -> R.string.activity_status_interview
        ActivityRecordStatus.ACCEPTED -> R.string.activity_status_accepted
        ActivityRecordStatus.REJECTED -> R.string.activity_status_rejected
        ActivityRecordStatus.WITHDRAWN -> R.string.activity_status_withdrawn
    }
)

internal fun statusTone(status: ActivityRecordStatus): AppPillTone = when (status) {
    ActivityRecordStatus.UNDER_REVIEW -> AppPillTone.WARN
    ActivityRecordStatus.SHORTLISTED -> AppPillTone.INFO
    ActivityRecordStatus.INTERVIEW -> AppPillTone.OK
    ActivityRecordStatus.ACCEPTED -> AppPillTone.NEUTRAL
    ActivityRecordStatus.REJECTED -> AppPillTone.BAD
    ActivityRecordStatus.WITHDRAWN -> AppPillTone.NEUTRAL
}

@Composable
private fun avatarBackground(tone: ActivityAvatarTone): Color {
    val palette = LocalAppPalette.current
    return when (tone) {
        ActivityAvatarTone.NEUTRAL -> palette.paperSecondary
        ActivityAvatarTone.SAND -> Color(0xFFE6DECD)
        ActivityAvatarTone.SAGE -> Color(0xFFE3E6DD)
    }
}

/** "منذ اليوم" / "منذ 3 أيام" / "منذ أسبوع" / "2024". */
@Composable
internal fun sinceLabel(epochMillis: Long): String {
    val now = System.currentTimeMillis()
    return when (val style = ActivityFormat.sinceStyle(epochMillis, now)) {
        SinceStyle.Today -> appString(R.string.activity_since_today)
        SinceStyle.Yesterday -> appString(R.string.activity_since_yesterday)
        is SinceStyle.Days -> appString(R.string.activity_since_days, style.count)
        SinceStyle.Week -> appString(R.string.activity_since_week)
        is SinceStyle.Weeks -> appString(R.string.activity_since_weeks, style.count)
        is SinceStyle.Months -> appString(R.string.activity_since_months, style.count)
        is SinceStyle.Year -> style.year.toString()
    }
}
