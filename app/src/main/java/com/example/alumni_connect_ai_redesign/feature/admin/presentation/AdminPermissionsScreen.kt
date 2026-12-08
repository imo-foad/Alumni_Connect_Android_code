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
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind

/**
 * الصلاحيات والملكية (٥٧): منح وسحب أدمن بمعرّف UUID وسبب ٨–١٠٠٠ حرف (السحب بتأكيد)،
 * وصفّا "نقل مالك الشركة" و"نقل منشئ الشركة" بزرّ "فتح" لكل واحد.
 */
@Composable
fun AdminPermissionsScreenRoute(
    viewModel: AdminPermissionsViewModel,
    onBack: () -> Unit,
    onOpenTab: (AdminTab) -> Unit,
    onOpenOwnership: (OwnershipKind) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            is AdminPermissionsEvent.Done -> toast(
                if (event.action == AdminGrantAction.GRANT) R.string.ad_perm_granted else R.string.ad_perm_revoked
            )
            is AdminPermissionsEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminPermissionsScreen(
        state = state,
        onBack = onBack,
        onOpenTab = onOpenTab,
        onUserId = viewModel::onUserId,
        onReason = viewModel::onReason,
        onGrant = viewModel::grant,
        onRevoke = viewModel::revoke,
        onConfirmRevoke = viewModel::confirmRevoke,
        onDismissConfirm = viewModel::dismissConfirm,
        onOpenOwnership = onOpenOwnership
    )
}

@Composable
fun AdminPermissionsScreen(
    state: AdminPermissionsUiState,
    onBack: () -> Unit,
    onOpenTab: (AdminTab) -> Unit,
    onUserId: (String) -> Unit,
    onReason: (String) -> Unit,
    onGrant: () -> Unit,
    onRevoke: () -> Unit,
    onConfirmRevoke: () -> Unit,
    onDismissConfirm: () -> Unit,
    onOpenOwnership: (OwnershipKind) -> Unit
) {
    AdminScreenFrame(
        title = appString(R.string.ad_perm_title),
        onBack = onBack,
        isLoading = false,
        error = null,
        onRetry = {},
        activeTab = AdminTab.PERMISSIONS,
        onSelectTab = onOpenTab
    ) {
        AdminSectionTitle(text = appString(R.string.ad_perm_admin_section))
        AdminUuidField(
            value = state.userId,
            onValueChange = onUserId,
            label = appString(R.string.ad_perm_user_id),
            error = state.userIdError,
            enabled = !state.isSubmitting
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AppButton(
                text = appString(R.string.ad_perm_grant),
                onClick = onGrant,
                enabled = !state.isSubmitting,
                modifier = Modifier.weight(1f)
            )
            AppButton(
                text = appString(R.string.ad_perm_revoke),
                onClick = onRevoke,
                variant = AppButtonVariant.Danger,
                enabled = !state.isSubmitting,
                modifier = Modifier.weight(1f)
            )
        }
        AdminReasonField(
            value = state.reason,
            onValueChange = onReason,
            label = appString(R.string.ad_reason),
            placeholder = appString(R.string.ad_perm_reason_ph),
            error = state.reasonError,
            enabled = !state.isSubmitting
        )

        AdminSectionTitle(text = appString(R.string.ad_perm_own_section))
        AdminCard {
            OwnershipRow(
                title = appString(R.string.ad_own_owner),
                subtitle = appString(R.string.ad_own_owner_sub),
                showDivider = true,
                onOpen = { onOpenOwnership(OwnershipKind.OWNER) }
            )
            OwnershipRow(
                title = appString(R.string.ad_own_creator),
                subtitle = appString(R.string.ad_own_creator_sub),
                showDivider = false,
                onOpen = { onOpenOwnership(OwnershipKind.CREATOR) }
            )
        }
        AdminHint(text = appString(R.string.ad_perm_hint))
    }

    if (state.confirmingRevoke) {
        AdminConfirmDialog(
            title = appString(R.string.ad_perm_revoke_title),
            body = appString(R.string.ad_perm_revoke_body),
            confirmText = appString(R.string.ad_perm_revoke),
            onConfirm = onConfirmRevoke,
            onDismiss = onDismissConfirm
        )
    }
}

@Composable
private fun OwnershipRow(title: String, subtitle: String, showDivider: Boolean, onOpen: () -> Unit) {
    AppListRow(
        title = title,
        subtitle = subtitle,
        showDivider = showDivider,
        onClick = onOpen,
        trailing = {
            AppButton(
                text = appString(R.string.ad_open),
                onClick = onOpen,
                size = com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize.Small,
                variant = AppButtonVariant.Secondary
            )
        }
    )
}
