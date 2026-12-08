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
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AdminTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest

/** طلبات حذف الحساب (٥٦): اختيار طلب وملاحظة ٨–١٠٠٠ حرف، رفض أو موافقة (الموافقة بتأكيد). */
@Composable
fun AdminDeletionsScreenRoute(
    viewModel: AdminDeletionsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            is AdminDeletionsEvent.Decided -> toast(
                if (event.decision == DeletionDecision.APPROVE) R.string.ad_del_approved else R.string.ad_del_rejected
            )
            is AdminDeletionsEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminDeletionsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelect = viewModel::select,
        onNote = viewModel::onNote,
        onDecision = viewModel::requestDecision,
        onConfirmApprove = viewModel::confirmApprove,
        onDismissConfirm = viewModel::dismissConfirm
    )
}

@Composable
fun AdminDeletionsScreen(
    state: AdminDeletionsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelect: (String) -> Unit,
    onNote: (String) -> Unit,
    onDecision: (DeletionDecision) -> Unit,
    onConfirmApprove: () -> Unit,
    onDismissConfirm: () -> Unit
) {
    val canDecide = state.selectedId != null && !state.isSubmitting
    AdminScreenFrame(
        title = appString(R.string.ad_del_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        bottomBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                AppButton(
                    text = appString(R.string.ad_del_reject),
                    onClick = { onDecision(DeletionDecision.REJECT) },
                    variant = AppButtonVariant.Danger,
                    enabled = canDecide,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = appString(R.string.ad_del_approve),
                    onClick = { onDecision(DeletionDecision.APPROVE) },
                    enabled = canDecide,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        if (state.requests.isEmpty()) {
            AppEmptyState(
                icon = R.drawable.ic_trash,
                title = appString(R.string.ad_del_empty_title),
                body = appString(R.string.ad_del_empty_body)
            )
        } else {
            AdminCard {
                state.requests.forEachIndexed { index, request ->
                    DeletionRow(
                        number = index + 1,
                        request = request,
                        selected = request.id == state.selectedId,
                        showDivider = index != state.requests.lastIndex,
                        onClick = { onSelect(request.id) }
                    )
                }
            }
        }
        AdminReasonField(
            value = state.note,
            onValueChange = onNote,
            label = appString(R.string.ad_del_note),
            optionalLabel = appString(R.string.ad_del_note_tag),
            placeholder = appString(R.string.ad_del_note_ph),
            error = state.noteError,
            enabled = !state.isSubmitting
        )
        AdminHint(text = appString(R.string.ad_del_hint))
    }

    if (state.confirming) {
        AdminConfirmDialog(
            title = appString(R.string.ad_del_confirm_title),
            body = appString(R.string.ad_del_confirm_body),
            confirmText = appString(R.string.ad_del_approve),
            onConfirm = onConfirmApprove,
            onDismiss = onDismissConfirm
        )
    }
}

@Composable
private fun DeletionRow(number: Int, request: DeletionRequest, selected: Boolean, showDivider: Boolean, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    Box(modifier = Modifier.background(if (selected) palette.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)) {
        AppListRow(
            title = appString(R.string.ad_del_row_title),
            subtitle = appString(R.string.ad_del_row_sub, ArabicDates.deadlineFull(request.requestedAtMillis)),
            showDivider = showDivider,
            onClick = onClick,
            leading = { AppAvatar(initial = number.toString(), size = 30.dp) },
            trailing = { AppStatusPill(text = appString(R.string.ad_del_pending), tone = AppPillTone.WARN) }
        )
    }
}
