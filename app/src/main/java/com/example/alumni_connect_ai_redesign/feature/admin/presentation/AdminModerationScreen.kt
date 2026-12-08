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
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AdminTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStrip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStripItem
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport
import com.example.alumni_connect_ai_redesign.domain.model.ReportTarget
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules

/**
 * الإشراف الاجتماعي (٥٤): طابور وسجل. إخفاء أو تجاهل بيفتح خطوة السبب الأول، والتنفيذ
 * مش بيحصل قبل سبب صالح (٥–١٠٠٠ حرف). استعادة محتوى مخفي بتطلب سبب برضه.
 */
@Composable
fun AdminModerationScreenRoute(
    viewModel: AdminModerationViewModel,
    onBack: () -> Unit,
    onOpenTab: (AdminTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            AdminModerationEvent.Acted -> toast(R.string.ad_mod_acted)
            AdminModerationEvent.Restored -> toast(R.string.ad_mod_restored)
            is AdminModerationEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminModerationScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenTab = onOpenTab,
        onTab = viewModel::onTab,
        onAction = viewModel::startAction,
        onRestore = viewModel::startRestore,
        onReason = viewModel::onReason,
        onCancel = viewModel::cancelPending,
        onConfirm = viewModel::confirm
    )
}

@Composable
fun AdminModerationScreen(
    state: AdminModerationUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (AdminTab) -> Unit,
    onTab: (ModerationTab) -> Unit,
    onAction: (String, ModerationAction) -> Unit,
    onRestore: (String) -> Unit,
    onReason: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AdminScreenFrame(
        title = appString(R.string.ad_mod_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        activeTab = AdminTab.MODERATION,
        onSelectTab = onOpenTab
    ) {
        AppTabStrip(
            items = listOf(
                AppTabStripItem(
                    label = appString(R.string.ad_mod_tab_queue, state.queue.size),
                    selected = state.tab == ModerationTab.QUEUE,
                    onClick = { onTab(ModerationTab.QUEUE) }
                ),
                AppTabStripItem(
                    label = appString(R.string.ad_mod_tab_log),
                    selected = state.tab == ModerationTab.LOG,
                    onClick = { onTab(ModerationTab.LOG) }
                )
            )
        )

        when (state.tab) {
            ModerationTab.QUEUE -> QueueList(state, onAction)
            ModerationTab.LOG -> LogList(state, onRestore)
        }

        val pending = state.pending
        val valid = AdminReasonRules.validate(state.reason, AdminReasonLimits.MODERATION_MIN) == null
        if (state.tab == ModerationTab.QUEUE || pending is PendingModeration.Restore) {
            ReasonCard(state = state, pending = pending, enabled = pending != null && valid && !state.isSubmitting, onReason = onReason, onCancel = onCancel, onConfirm = onConfirm)
        }
        AdminHint(text = appString(R.string.ad_mod_log_hint))
    }
}

@Composable
private fun QueueList(state: AdminModerationUiState, onAction: (String, ModerationAction) -> Unit) {
    if (state.queue.isEmpty()) {
        AppEmptyState(
            icon = R.drawable.ic_shield,
            title = appString(R.string.ad_mod_empty_title),
            body = appString(R.string.ad_mod_empty_body)
        )
        return
    }
    val pending = state.pending as? PendingModeration.Act
    state.queue.forEach { report ->
        ReportCard(
            report = report,
            selected = pending?.reportId == report.id,
            selectedAction = pending?.takeIf { it.reportId == report.id }?.action,
            enabled = !state.isSubmitting,
            onAction = { onAction(report.id, it) }
        )
    }
}

@Composable
private fun ReportCard(
    report: ModerationReport,
    selected: Boolean,
    selectedAction: ModerationAction?,
    enabled: Boolean,
    onAction: (ModerationAction) -> Unit
) {
    val palette = LocalAppPalette.current
    AdminCard {
        AppListRow(
            title = "${report.reason.name}",
            subtitle = appString(
                R.string.ad_mod_target_count,
                appString(report.target.labelRes()),
                reportCountText(report.reportCount)
            ),
            showDivider = false,
            trailing = { AppStatusPill(text = appString(R.string.ad_age_hours, report.ageHours), tone = AppPillTone.NEUTRAL, showDot = false) }
        )
        Text(
            text = report.excerpt,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            color = palette.inkSecondary,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            AppButton(
                text = appString(R.string.ad_mod_hide),
                onClick = { onAction(ModerationAction.HIDE) },
                size = AppButtonSize.Small,
                variant = if (selected && selectedAction == ModerationAction.HIDE) AppButtonVariant.Primary else AppButtonVariant.Secondary,
                enabled = enabled
            )
            AppButton(
                text = appString(R.string.ad_mod_dismiss),
                onClick = { onAction(ModerationAction.DISMISS) },
                size = AppButtonSize.Small,
                variant = if (selected && selectedAction == ModerationAction.DISMISS) AppButtonVariant.Primary else AppButtonVariant.Secondary,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun reportCountText(count: Int): String = when (count) {
    1 -> appString(R.string.ad_report_one)
    2 -> appString(R.string.ad_report_two)
    else -> appString(R.string.ad_report_many, count)
}

fun ReportTarget.labelRes(): Int = when (this) {
    ReportTarget.POST -> R.string.ad_target_post
    ReportTarget.COMMENT -> R.string.ad_target_comment
}

fun ModerationAction.logLabelRes(): Int = when (this) {
    ModerationAction.HIDE -> R.string.ad_log_hide
    ModerationAction.REMOVE -> R.string.ad_log_remove
    ModerationAction.DISMISS -> R.string.ad_log_dismiss
}

@Composable
private fun LogList(state: AdminModerationUiState, onRestore: (String) -> Unit) {
    if (state.log.isEmpty()) {
        AppEmptyState(
            icon = R.drawable.ic_shield,
            title = appString(R.string.ad_mod_log_empty_title),
            body = appString(R.string.ad_mod_log_empty_body)
        )
        return
    }
    AdminCard {
        state.log.forEachIndexed { index, entry ->
            LogRow(entry, showDivider = index != state.log.lastIndex, enabled = !state.isSubmitting, onRestore = onRestore)
        }
    }
}

@Composable
private fun LogRow(entry: ModerationLogEntry, showDivider: Boolean, enabled: Boolean, onRestore: (String) -> Unit) {
    AppListRow(
        title = appString(R.string.ad_mod_log_title, appString(entry.action.logLabelRes()), appString(entry.target.labelRes())),
        subtitle = appString(R.string.ad_mod_log_sub, entry.reason, ArabicDates.deadlineFull(entry.atMillis)),
        showDivider = showDivider,
        trailing = {
            if (entry.canRestore) {
                AppButton(
                    text = appString(R.string.ad_mod_restore),
                    onClick = { onRestore(entry.id) },
                    size = AppButtonSize.Small,
                    variant = AppButtonVariant.Secondary,
                    enabled = enabled
                )
            }
        }
    )
}

@Composable
private fun ReasonCard(
    state: AdminModerationUiState,
    pending: PendingModeration?,
    enabled: Boolean,
    onReason: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AdminReasonField(
        value = state.reason,
        onValueChange = onReason,
        label = appString(R.string.ad_mod_reason_label),
        optionalLabel = appString(R.string.ad_mod_reason_tag),
        placeholder = appString(R.string.ad_mod_reason_ph),
        error = state.reasonError,
        enabled = !state.isSubmitting
    )
    AdminHint(text = appString(R.string.ad_mod_reason_hint))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        if (pending != null) {
            AppButton(
                text = appString(R.string.co_cancel),
                onClick = onCancel,
                variant = AppButtonVariant.Secondary,
                enabled = !state.isSubmitting,
                modifier = Modifier.weight(1f)
            )
        }
        AppButton(
            text = appString(R.string.ad_mod_confirm),
            onClick = onConfirm,
            enabled = enabled,
            modifier = Modifier.weight(if (pending != null) 1.6f else 1f)
        )
    }
}
