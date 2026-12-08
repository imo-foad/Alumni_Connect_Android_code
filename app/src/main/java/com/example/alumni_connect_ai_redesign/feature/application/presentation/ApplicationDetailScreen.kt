package com.example.alumni_connect_ai_redesign.feature.application.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimeline
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimelineEntry
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument

/**
 * شاشة ١٣ — تفاصيل الطلب وسجل الحالات.
 *
 * السجل بيتعرض كما سجّله النظام (نص المساعدة تحت الكارت بيقول كده)، والسحب
 * بيسأل الأول لأن المستند بيرسمه كزر خطر مفرد.
 */
@Composable
fun ApplicationDetailScreenRoute(
    viewModel: ApplicationDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ApplicationDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onWithdrawClicked = viewModel::onWithdrawClicked,
        onWithdrawDismissed = viewModel::onWithdrawDismissed,
        onWithdrawConfirmed = viewModel::confirmWithdraw
    )
}

@Composable
fun ApplicationDetailScreen(
    state: ApplicationDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onWithdrawClicked: () -> Unit,
    onWithdrawDismissed: () -> Unit,
    onWithdrawConfirmed: () -> Unit
) {
    val palette = LocalAppPalette.current
    val loadError = state.loadError
    val application = state.application

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.application_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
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

            loadError != null -> AppErrorView(
                error = loadError,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            application != null -> ApplicationContent(
                application = application,
                isWithdrawing = state.isWithdrawing,
                withdrawErrorText = state.withdrawError?.let { appString(it.messageRes()) },
                canWithdraw = state.canWithdraw,
                onWithdrawClicked = onWithdrawClicked
            )
        }
    }

    if (state.isWithdrawDialogVisible) {
        AlertDialog(
            onDismissRequest = onWithdrawDismissed,
            title = { Text(text = appString(R.string.application_withdraw_title)) },
            text = { Text(text = appString(R.string.application_withdraw_body)) },
            confirmButton = {
                TextButton(onClick = onWithdrawConfirmed) {
                    Text(
                        text = appString(R.string.application_withdraw_confirm),
                        color = palette.error,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onWithdrawDismissed) {
                    Text(
                        text = appString(R.string.application_withdraw_dismiss),
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

@Composable
private fun ColumnScope.ApplicationContent(
    application: Application,
    isWithdrawing: Boolean,
    withdrawErrorText: String?,
    canWithdraw: Boolean,
    onWithdrawClicked: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            AppAvatar(
                initial = application.target.organizationName.take(1),
                size = 42.dp,
                shape = AppAvatarShape.SQUARE
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = application.target.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.ink
                )
                Text(
                    text = appString(
                        R.string.application_meta,
                        application.target.organizationName,
                        submittedLabel(application.submittedAtEpochMillis)
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AppStatusPill(
            text = statusLabel(application.status),
            tone = statusTone(application.status)
        )

        Spacer(modifier = Modifier.height(18.dp))

        AppSectionLabel(text = appString(R.string.application_timeline_section))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.card)
                .padding(14.dp)
        ) {
            AppTimeline(
                entries = application.events.map { event ->
                    AppTimelineEntry(
                        title = statusLabel(event.status),
                        stamp = ArabicDates.timelineStamp(event.atEpochMillis),
                        highlighted = event.status != ApplicationStatus.WITHDRAWN
                    )
                }
            )
        }

        Text(
            text = appString(R.string.application_timeline_hint),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 16.sp),
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        AppSectionLabel(text = appString(R.string.application_cv_section))

        application.attachedCv?.let { cv ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.card)
                    .padding(horizontal = 12.dp)
            ) {
                AttachedCvRow(cv)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AppButton(
            text = appString(R.string.application_withdraw),
            onClick = onWithdrawClicked,
            modifier = Modifier.fillMaxWidth(),
            variant = AppButtonVariant.Danger,
            enabled = canWithdraw && !isWithdrawing
        )

        if (withdrawErrorText != null) {
            Text(
                text = withdrawErrorText,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = palette.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun AttachedCvRow(cv: CvDocument) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_doc),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cv.fileName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
            Text(
                text = appString(R.string.application_cv_size, cv.sizeKb),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 1.dp)
            )
        }

        AppStatusPill(
            text = if (cv.isActive) appString(R.string.cv_active) else appString(R.string.cv_inactive),
            tone = if (cv.isActive) AppPillTone.OK else AppPillTone.NEUTRAL
        )
    }
}

/** "اليوم 4:15 م" / "أمس 4:15 م" / "12 نوفمبر 2026". */
@Composable
private fun submittedLabel(epochMillis: Long): String {
    val now = System.currentTimeMillis()
    return when {
        ArabicDates.isSameDay(epochMillis, now) -> appString(
            R.string.application_submitted_today,
            ArabicDates.clockTime(epochMillis)
        )

        ArabicDates.isYesterday(epochMillis, now) -> appString(
            R.string.application_submitted_yesterday,
            ArabicDates.clockTime(epochMillis)
        )

        else -> ArabicDates.latinDate(epochMillis)
    }
}

@Composable
private fun statusLabel(status: ApplicationStatus): String = appString(
    when (status) {
        ApplicationStatus.SUBMITTED -> R.string.status_submitted
        ApplicationStatus.UNDER_REVIEW -> R.string.status_under_review
        ApplicationStatus.SHORTLISTED -> R.string.status_shortlisted
        ApplicationStatus.INTERVIEW -> R.string.status_interview
        ApplicationStatus.ACCEPTED -> R.string.status_accepted
        ApplicationStatus.REJECTED -> R.string.status_rejected
        ApplicationStatus.WITHDRAWN -> R.string.status_withdrawn
    }
)

private fun statusTone(status: ApplicationStatus): AppPillTone = when (status) {
    ApplicationStatus.SUBMITTED -> AppPillTone.INFO
    ApplicationStatus.UNDER_REVIEW -> AppPillTone.WARN
    ApplicationStatus.SHORTLISTED -> AppPillTone.INFO
    ApplicationStatus.INTERVIEW -> AppPillTone.WARN
    ApplicationStatus.ACCEPTED -> AppPillTone.OK
    ApplicationStatus.REJECTED -> AppPillTone.BAD
    ApplicationStatus.WITHDRAWN -> AppPillTone.NEUTRAL
}
