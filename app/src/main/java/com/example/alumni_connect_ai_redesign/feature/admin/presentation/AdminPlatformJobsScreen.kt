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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobStatus

/** وظائف المنصة (٥٥): صفين قابلين للاختيار، "تعديل المسودة" للمسودة و"إغلاق المنشورة" للمنشورة، و"وظيفة جديدة". */
@Composable
fun AdminPlatformJobsScreenRoute(
    viewModel: AdminPlatformJobsViewModel,
    onBack: () -> Unit,
    onNewJob: () -> Unit,
    onEditJob: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            AdminPlatformJobsEvent.Closed -> toast(R.string.ad_jobs_closed)
            is AdminPlatformJobsEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminPlatformJobsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelect = viewModel::select,
        onEdit = { state.selectedId?.let(onEditJob) },
        onClose = viewModel::closeSelected,
        onNewJob = onNewJob
    )
}

@Composable
fun AdminPlatformJobsScreen(
    state: AdminPlatformJobsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelect: (String) -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
    onNewJob: () -> Unit
) {
    val palette = LocalAppPalette.current
    AdminScreenFrame(
        title = appString(R.string.ad_jobs_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                AppButton(
                    text = appString(R.string.ad_jobs_new),
                    onClick = onNewJob,
                    fillMaxWidth = true
                )
            }
        }
    ) {
        if (state.jobs.isEmpty()) {
            AppEmptyState(
                icon = R.drawable.ic_brief,
                title = appString(R.string.ad_jobs_empty_title),
                body = appString(R.string.ad_jobs_empty_body)
            )
        } else {
            AdminCard {
                state.jobs.forEachIndexed { index, job ->
                    JobRow(job, selected = job.id == state.selectedId, showDivider = index != state.jobs.lastIndex, onClick = { onSelect(job.id) })
                }
            }
        }

        AppSectionLabel(text = appString(R.string.ad_jobs_actions), topPadding = 6.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AppButton(
                text = appString(R.string.ad_jobs_edit),
                onClick = onEdit,
                enabled = state.canEdit,
                variant = AppButtonVariant.Secondary,
                modifier = Modifier.weight(1f)
            )
            AppButton(
                text = appString(R.string.ad_jobs_close),
                onClick = onClose,
                enabled = state.canClose,
                variant = AppButtonVariant.Secondary,
                modifier = Modifier.weight(1f)
            )
        }
        AdminHint(text = appString(R.string.ad_jobs_hint))
    }
}

@Composable
private fun JobRow(job: PlatformJob, selected: Boolean, showDivider: Boolean, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val subtitle = when (job.status) {
        PlatformJobStatus.DRAFT -> appString(R.string.ad_jobs_sub_draft)
        PlatformJobStatus.PUBLISHED -> appString(R.string.ad_jobs_sub_published, job.applicantCount)
        PlatformJobStatus.CLOSED -> appString(R.string.ad_jobs_sub_closed)
    }
    Box(modifier = Modifier.background(if (selected) palette.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)) {
        AppListRow(
            title = job.title,
            subtitle = subtitle,
            showDivider = showDivider,
            onClick = onClick,
            trailing = { AppStatusPill(text = appString(job.status.labelRes()), tone = job.status.tone()) }
        )
    }
}

fun PlatformJobStatus.labelRes(): Int = when (this) {
    PlatformJobStatus.DRAFT -> R.string.ad_jobs_st_draft
    PlatformJobStatus.PUBLISHED -> R.string.ad_jobs_st_published
    PlatformJobStatus.CLOSED -> R.string.ad_jobs_st_closed
}

fun PlatformJobStatus.tone(): AppPillTone = when (this) {
    PlatformJobStatus.DRAFT -> AppPillTone.INFO
    PlatformJobStatus.PUBLISHED -> AppPillTone.OK
    PlatformJobStatus.CLOSED -> AppPillTone.NEUTRAL
}
