package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimeline
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimelineEntry
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantDetail
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.DecisionStatuses

/** مراجعة متقدم (٥٠): ملخص، السيرة، سجل الحالات، وقرار من خمس خيارات. من غير تبويبات. */
@Composable
fun ApplicantReviewScreenRoute(
    viewModel: ApplicantReviewViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyEvents(viewModel.events) { event, toast ->
        when (event) {
            ApplicantReviewEvent.Saved -> toast(R.string.co_review_saved)
            is ApplicantReviewEvent.Failed -> toast(event.error.messageRes())
        }
    }
    ApplicantReviewScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelect = viewModel::onSelect,
        onSave = viewModel::save
    )
}

@Composable
fun ApplicantReviewScreen(
    state: ApplicantReviewUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelect: (ApplicantStatus) -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalAppPalette.current
    CompanyScreenFrame(
        title = appString(R.string.co_review_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        backIcon = R.drawable.ic_close,
        bottomBar = {
            AppActionBar {
                AppButton(
                    text = appString(R.string.co_cancel),
                    onClick = onBack,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = appString(R.string.co_review_save),
                    onClick = onSave,
                    enabled = state.canSave,
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    ) {
        val detail = state.detail ?: return@CompanyScreenFrame
        Header(detail)
        CvRow(detail)

        AppSectionLabel(text = appString(R.string.co_log), topPadding = 6.dp)
        CompanyCard {
            AppTimeline(
                entries = detail.history.mapIndexed { index, event ->
                    AppTimelineEntry(
                        title = event.status?.logLabel() ?: appString(R.string.co_age_sent),
                        stamp = ArabicDates.deadlineFull(event.atEpochMillis),
                        highlighted = index == 0
                    )
                },
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }

        AppSectionLabel(text = appString(R.string.co_decision), topPadding = 6.dp)
        AppSegmented(
            options = DecisionStatuses.map { it.label() },
            selectedIndex = DecisionStatuses.indexOf(state.selected ?: detail.status).coerceAtLeast(0),
            onSelect = { onSelect(DecisionStatuses[it]) },
            enabled = detail.canDecide && !state.isSaving,
            height = 34.dp,
            fontSize = 10.5f
        )
        if (state.selectionNotAllowed) {
            Text(
                text = appString(R.string.co_review_not_allowed),
                fontSize = 11.sp,
                color = palette.error
            )
        }
        CompanyHint(text = appString(R.string.co_review_hint))
    }
}

@Composable
private fun ApplicantStatus.logLabel(): String =
    if (this == ApplicantStatus.REVIEW) appString(R.string.co_log_review) else label()

@Composable
private fun Header(detail: ApplicantDetail) {
    val palette = LocalAppPalette.current
    val applied = when {
        detail.ageDays <= 0 -> appString(R.string.co_age_today)
        else -> ageLabel(detail.ageDays)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        AppAvatar(initial = ArabicDates.arabicDigits(detail.number), size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appString(R.string.co_app_row, detail.number),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
            Text(
                text = "${detail.opportunityTitle} · ${appString(R.string.co_applied, applied)}",
                fontSize = 11.5.sp,
                color = palette.inkTertiary
            )
        }
        AppStatusPill(text = detail.status.label(), tone = detail.status.tone())
    }
}

@Composable
private fun CvRow(detail: ApplicantDetail) {
    val palette = LocalAppPalette.current
    val cv = detail.cv
    CompanyCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(palette.paperSecondary, RoundedCornerShape(9.dp))
                    .border(1.dp, palette.line, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_doc),
                    contentDescription = null,
                    tint = palette.inkTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cv?.fileName ?: appString(R.string.co_cv_none),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                if (cv != null) {
                    Text(
                        text = appString(R.string.co_cv_sub, cv.sizeKb),
                        fontSize = 11.sp,
                        color = palette.inkTertiary
                    )
                }
            }
            if (cv != null) {
                AppStatusPill(
                    text = appString(if (cv.active) R.string.co_cv_active else R.string.co_cv_inactive),
                    tone = if (cv.active) AppPillTone.OK else AppPillTone.NEUTRAL
                )
            }
        }
    }
}
