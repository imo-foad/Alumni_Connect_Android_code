package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AdminTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import androidx.compose.foundation.clickable
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimeline
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimelineEntry
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany
import com.example.alumni_connect_ai_redesign.domain.model.VerificationEventKind

/** مراجعة الشركات (٥٢): شركة في كل مرة، قرار وسبب إلزامي، ومن غير تبويبات. */
@Composable
fun AdminCompaniesScreenRoute(
    viewModel: AdminCompaniesViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            AdminCompaniesEvent.Decided -> toast(R.string.ad_decided)
            is AdminCompaniesEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminCompaniesScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onNext = viewModel::next,
        onDecision = viewModel::onDecision,
        onReason = viewModel::onReason,
        onSubmit = viewModel::submit
    )
}

@Composable
fun AdminCompaniesScreen(
    state: AdminCompaniesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onDecision: (CompanyDecision) -> Unit,
    onReason: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val company = state.current
    AdminScreenFrame(
        title = appString(R.string.ad_co_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        topTrailing = if (state.queue.size > 1) {
            {
                Text(
                    text = "${state.index + 1} / ${state.queue.size}",
                    fontSize = 12.sp,
                    color = LocalAppPalette.current.inkTertiary,
                    modifier = Modifier.clickable(onClick = onNext)
                )
            }
        } else if (state.queue.isNotEmpty()) {
            { Text(text = "1 / 1", fontSize = 12.sp, color = LocalAppPalette.current.inkTertiary) }
        } else {
            null
        },
        bottomBar = if (company != null) {
            { DecisionBar(confirmText = appString(R.string.ad_confirm_decision), busy = state.isSubmitting, onCancel = onBack, onConfirm = onSubmit) }
        } else {
            null
        }
    ) {
        if (company == null) {
            AppEmptyState(
                icon = R.drawable.ic_building,
                title = appString(R.string.ad_co_empty_title),
                body = appString(R.string.ad_co_empty_body)
            )
            return@AdminScreenFrame
        }
        CompanyCardBlock(company)

        val options = CompanyDecision.entries
        AppSectionLabel(text = appString(R.string.ad_decision), topPadding = 6.dp)
        AppSegmented(
            options = options.map { appString(it.labelRes()) },
            selectedIndex = options.indexOf(state.decision).coerceAtLeast(0),
            onSelect = { onDecision(options[it]) },
            enabled = !state.isSubmitting
        )
        AdminReasonField(
            value = state.reason,
            onValueChange = onReason,
            label = appString(R.string.ad_reason_decision),
            placeholder = appString(R.string.ad_reason_decision_ph),
            error = state.reasonError,
            enabled = !state.isSubmitting
        )

        AppSectionLabel(text = appString(R.string.ad_co_history), topPadding = 6.dp)
        AdminCard {
            AppTimeline(
                entries = company.history.mapIndexed { index, event ->
                    AppTimelineEntry(
                        title = appString(
                            when (event.kind) {
                                VerificationEventKind.CREATED -> R.string.co_ev_created
                                VerificationEventKind.VERIFIED -> R.string.co_ev_verified
                                VerificationEventKind.REJECTED -> R.string.co_ev_rejected
                                VerificationEventKind.SUSPENDED -> R.string.co_ev_suspended
                            }
                        ),
                        stamp = ArabicDates.deadlineFull(event.atEpochMillis),
                        highlighted = index == 0
                    )
                },
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }
        AdminHint(text = appString(R.string.ad_co_hint))
    }
}

@Composable
private fun CompanyCardBlock(company: ReviewCompany) {
    AdminCard {
        AppListRow(
            title = company.name,
            subtitle = appString(
                R.string.ad_co_created_by,
                company.creatorName,
                ArabicDates.deadlineFull(company.createdAtMillis)
            ),
            showDivider = false,
            leading = { AppAvatar(initial = company.initial, size = 36.dp) },
            trailing = {
                AppStatusPill(
                    text = company.verification.name,
                    tone = when (company.verification) {
                        CompanyVerification.VERIFIED -> AppPillTone.OK
                        CompanyVerification.PENDING -> AppPillTone.WARN
                        CompanyVerification.REJECTED, CompanyVerification.SUSPENDED -> AppPillTone.BAD
                    }
                )
            }
        )
    }
}

fun CompanyDecision.labelRes(): Int = when (this) {
    CompanyDecision.VERIFY -> R.string.ad_dec_verify
    CompanyDecision.REJECT -> R.string.ad_dec_reject
    CompanyDecision.SUSPEND -> R.string.ad_dec_suspend
}

/** شريط إجراءات سفلي: إلغاء + إجراء رئيسي (٥٢ و٥٣). */
@Composable
fun DecisionBar(confirmText: String, busy: Boolean, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        AppButton(
            text = appString(R.string.co_cancel),
            onClick = onCancel,
            variant = AppButtonVariant.Secondary,
            enabled = !busy,
            modifier = Modifier.weight(1f)
        )
        AppButton(
            text = confirmText,
            onClick = onConfirm,
            enabled = !busy,
            modifier = Modifier.weight(1.6f)
        )
    }
}
