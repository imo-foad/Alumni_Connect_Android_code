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
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind

/** نموذج نقل المالك أو المنشئ (من "فتح" في ٥٧). مفيش إطار له. */
@Composable
fun AdminOwnershipScreenRoute(
    viewModel: AdminOwnershipViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            AdminOwnershipEvent.Transferred -> {
                toast(R.string.ad_own_done)
                onBack()
            }
            is AdminOwnershipEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminOwnershipScreen(
        state = state,
        onBack = onBack,
        onCompanyId = viewModel::onCompanyId,
        onNewUserId = viewModel::onNewUserId,
        onReason = viewModel::onReason,
        onSubmit = viewModel::submit
    )
}

@Composable
fun AdminOwnershipScreen(
    state: AdminOwnershipUiState,
    onBack: () -> Unit,
    onCompanyId: (String) -> Unit,
    onNewUserId: (String) -> Unit,
    onReason: (String) -> Unit,
    onSubmit: () -> Unit
) {
    AdminScreenFrame(
        title = appString(if (state.kind == OwnershipKind.OWNER) R.string.ad_own_owner else R.string.ad_own_creator),
        onBack = onBack,
        isLoading = false,
        error = null,
        onRetry = {},
        bottomBar = { DecisionBar(confirmText = appString(R.string.ad_own_submit), busy = state.isSubmitting, onCancel = onBack, onConfirm = onSubmit) }
    ) {
        AdminUuidField(
            value = state.draft.companyId,
            onValueChange = onCompanyId,
            label = appString(R.string.ad_own_company_id),
            error = state.companyIdError,
            enabled = !state.isSubmitting
        )
        AdminUuidField(
            value = state.draft.newUserId,
            onValueChange = onNewUserId,
            label = appString(R.string.ad_own_new_user),
            error = state.userIdError,
            enabled = !state.isSubmitting
        )
        AdminReasonField(
            value = state.draft.reason,
            onValueChange = onReason,
            label = appString(R.string.ad_reason),
            placeholder = appString(R.string.ad_perm_reason_ph),
            error = state.reasonError,
            enabled = !state.isSubmitting
        )
        AdminHint(text = appString(R.string.ad_perm_hint))
    }
}
