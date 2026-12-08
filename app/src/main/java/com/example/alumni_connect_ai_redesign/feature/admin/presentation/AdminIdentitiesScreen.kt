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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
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
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest

/** مراجعة الهويات (٥٣): هوية تجريبية في كل مرة، اعتماد أو رفض بسبب إلزامي، ومن غير تبويبات. */
@Composable
fun AdminIdentitiesScreenRoute(
    viewModel: AdminIdentitiesViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            AdminIdentitiesEvent.Decided -> toast(R.string.ad_decided)
            is AdminIdentitiesEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminIdentitiesScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onDecision = viewModel::onDecision,
        onReason = viewModel::onReason,
        onSubmit = viewModel::submit
    )
}

@Composable
fun AdminIdentitiesScreen(
    state: AdminIdentitiesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onDecision: (IdentityDecision) -> Unit,
    onReason: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val request = state.current
    AdminScreenFrame(
        title = appString(R.string.ad_id_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        bottomBar = if (request != null) {
            { DecisionBar(confirmText = appString(R.string.ad_save_decision), busy = state.isSubmitting, onCancel = onBack, onConfirm = onSubmit) }
        } else {
            null
        }
    ) {
        if (request == null) {
            AppEmptyState(
                icon = R.drawable.ic_id,
                title = appString(R.string.ad_id_empty_title),
                body = appString(R.string.ad_id_empty_body)
            )
            return@AdminScreenFrame
        }
        RequestCard(request)

        val options = IdentityDecision.entries
        AppSectionLabel(text = appString(R.string.ad_decision), topPadding = 6.dp)
        AppSegmented(
            options = options.map {
                appString(if (it == IdentityDecision.APPROVE) R.string.ad_id_approve else R.string.ad_id_reject)
            },
            selectedIndex = options.indexOf(state.decision).coerceAtLeast(0),
            onSelect = { onDecision(options[it]) },
            enabled = !state.isSubmitting
        )
        AdminReasonField(
            value = state.reason,
            onValueChange = onReason,
            label = appString(R.string.ad_reason),
            placeholder = appString(R.string.ad_reason_ph),
            error = state.reasonError,
            enabled = !state.isSubmitting
        )
        AppBanner(text = appString(R.string.ad_id_synthetic), icon = R.drawable.ic_alert)
    }
}

@Composable
private fun RequestCard(request: IdentityRequest) {
    AdminCard {
        AppListRow(
            title = appString(R.string.ad_id_request, appString(request.kind.labelRes())),
            subtitle = appString(R.string.ad_id_synth_ref, request.maskedRef),
            showDivider = true,
            leading = { AppAvatar(initial = appString(request.kind.labelRes()).take(1), size = 36.dp) },
            trailing = { AppStatusPill(text = appString(R.string.ad_id_pending), tone = AppPillTone.WARN) }
        )
        KeyValueRow(appString(R.string.ad_id_dept), request.department, divider = true)
        request.graduationYear?.let { year ->
            KeyValueRow(appString(R.string.ad_id_year), year.toString(), divider = true)
        }
        KeyValueRow(appString(R.string.ad_id_date), ArabicDates.deadlineFull(request.requestedAtMillis), divider = false)
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, divider: Boolean) {
    val palette = LocalAppPalette.current
    androidx.compose.foundation.layout.Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp)
        ) {
            Text(text = label, fontSize = 12.sp, color = palette.inkTertiary)
            Text(text = value, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.ink)
        }
        if (divider) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.line)
            )
        }
    }
}

fun IdentityKind.labelRes(): Int = when (this) {
    IdentityKind.GRADUATE -> R.string.ad_kind_graduate
    IdentityKind.STUDENT -> R.string.ad_kind_student
    IdentityKind.FACULTY -> R.string.ad_kind_faculty
    IdentityKind.COMPANY -> R.string.ad_kind_company
    IdentityKind.ADMIN -> R.string.ad_kind_admin
}
