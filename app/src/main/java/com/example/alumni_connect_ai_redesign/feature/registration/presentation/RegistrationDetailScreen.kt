package com.example.alumni_connect_ai_redesign.feature.registration.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppCard
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimeline
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimelineEntry
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/**
 * شاشتا ١٧ و١٨ — تسجيلي.
 *
 * نفس الشاشة في حالتين: تسجيل مؤكد، أو قائمة انتظار. الفرق في الشارة واللافتة
 * وسطر السجل، والملاحظة اللي تحت الكارت بتظهر مع التسجيل المؤكد بس زي ١٧.
 *
 * كارت البرنامج بيفتح تفاصيل البرنامج (١٥ و١٦).
 */
@Composable
fun RegistrationDetailScreenRoute(
    viewModel: RegistrationDetailViewModel,
    onBack: () -> Unit,
    onOpenProgram: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RegistrationDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenProgram = onOpenProgram,
        onCancelRequested = viewModel::onCancelRequested,
        onCancelDismissed = viewModel::onCancelDismissed,
        onCancelConfirmed = viewModel::onCancelConfirmed
    )
}

@Composable
fun RegistrationDetailScreen(
    state: RegistrationDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenProgram: (String) -> Unit,
    onCancelRequested: () -> Unit,
    onCancelDismissed: () -> Unit,
    onCancelConfirmed: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val registration = state.registration

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.registration_title),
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

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            registration != null -> RegistrationDetailContent(
                registration = registration,
                isCancelling = state.isCancelling,
                actionError = state.actionError,
                onOpenProgram = onOpenProgram,
                onCancelRequested = onCancelRequested
            )

            else -> Box(modifier = Modifier.weight(1f))
        }
    }

    if (state.isCancelDialogVisible) {
        CancelRegistrationDialog(
            onDismiss = onCancelDismissed,
            onConfirm = onCancelConfirmed
        )
    }
}

/** المحتوى القابل للتمرير — امتداد [ColumnScope] عشان `Modifier.weight`. */
@Composable
private fun ColumnScope.RegistrationDetailContent(
    registration: ProgramRegistration,
    isCancelling: Boolean,
    actionError: com.example.alumni_connect_ai_redesign.core.common.error.AppError?,
    onOpenProgram: (String) -> Unit,
    onCancelRequested: () -> Unit
) {
    val palette = LocalAppPalette.current
    val status = registration.status

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
    ) {
        RegistrationHeaderCard(
            registration = registration,
            onClick = { onOpenProgram(registration.program.id) }
        )

        AppBanner(
            text = appString(status.registrationBannerRes()),
            icon = status.registrationBannerIcon(),
            modifier = Modifier.padding(top = 12.dp)
        )

        AppSectionLabel(text = appString(R.string.registration_log_label))

        AppCard {
            AppTimeline(
                entries = registration.events.map { event ->
                    AppTimelineEntry(
                        title = appString(event.titleRes.labelRes()),
                        stamp = ArabicDates.timelineStamp(event.at.epochMillis),
                        body = appString(event.bodyRes.textRes())
                    )
                }
            )
        }

        // الملاحظة دي في ١٧ بس (تسجيل مؤكد). قائمة الانتظار مفيهاش ملاحظة.
        if (status == RegistrationStatus.REGISTERED) {
            Text(
                text = appString(R.string.registration_cancel_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 16.8.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val failure = actionError
        if (failure != null) {
            AppBanner(
                text = appString(failure.messageRes()),
                icon = R.drawable.ic_error_circle,
                tone = AppBannerTone.BAD,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        AppButton(
            text = appString(R.string.registration_cancel),
            onClick = onCancelRequested,
            variant = AppButtonVariant.Danger,
            fillMaxWidth = true,
            enabled = registration.canCancel && !isCancelling,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** كارت رأس الشاشة: اسم البرنامج وموعده وشارة الحالة، وبيعتح لتفاصيل البرنامج. */
@Composable
private fun RegistrationHeaderCard(
    registration: ProgramRegistration,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(12.dp)
    val program = registration.program
    val status = registration.status

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = program.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 19.6.sp
                ),
                color = palette.ink
            )
            Text(
                text = ArabicDates.latinDate(program.date.epochMillis) + " " +
                    program.modeShort,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        AppStatusPill(
            text = appString(status.shortPillRes()),
            tone = status.shortPillTone()
        )
    }
}

/** تأكيد الإلغاء — الإجراء تدميري، فبنأكّد قبل التنفيذ. */
@Composable
private fun CancelRegistrationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.ink,
        textContentColor = palette.inkSecondary,
        title = {
            Text(
                text = appString(R.string.registration_cancel_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        },
        text = {
            Text(
                text = appString(R.string.registration_cancel_body),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 19.2.sp
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = appString(R.string.registration_cancel_confirm),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.registration_cancel_dismiss),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.inkSecondary
                )
            }
        }
    )
}
