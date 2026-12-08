package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import android.widget.Toast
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus

/**
 * مشاريع التخرج تحت إشراف عضو هيئة التدريس — شاشة مش في التصميم.
 *
 * التصميم بيذكر "مشروع تخرج" كإنجاز للطالب بس، ومفيش أي شاشة إشراف. النسخة
 * دي أصغر حاجة متماسكة: قائمة المشاريع اللي بيشرف عليها العضو، بحالة كل مشروع
 * وشريط تقدّم، وأمر واحد "اعتماد الإنجاز" للمشاريع اللي لسه شغّالة — وكل
 * العناصر موجودة في نظام التصميم (`AppStatusPill`، شريط `.prog`، `AppButton`).
 */
@Composable
fun FacultyProjectsScreenRoute(
    viewModel: FacultyProjectsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val noticeText: String? = when (state.notice) {
        FacultyProjectsNotice.APPROVED -> appString(R.string.fac_project_approved)
        null -> null
    }

    LaunchedEffect(noticeText) {
        if (noticeText == null) return@LaunchedEffect
        Toast.makeText(context, noticeText, Toast.LENGTH_SHORT).show()
        viewModel.onNoticeShown()
    }

    FacultyProjectsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onRequestApprove = viewModel::requestApprove
    )

    val confirmProject = state.confirmProject
    if (confirmProject != null) {
        FacultyApproveDialog(
            projectTitle = confirmProject.title,
            onDismiss = viewModel::dismissConfirm,
            onConfirm = viewModel::confirmApprove
        )
    }
}

@Composable
fun FacultyProjectsScreen(
    state: FacultyProjectsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onRequestApprove: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.fac_projects_title),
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

            state.isEmpty -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .screenBottomInset()
                    .padding(
                        start = AppSpacing.screenGutter,
                        end = AppSpacing.screenGutter
                    )
            ) {
                AppEmptyState(
                    icon = R.drawable.ic_book,
                    title = appString(R.string.fac_projects_empty_title),
                    body = appString(R.string.fac_projects_empty_body)
                )
            }

            else -> ProjectsContent(
                state = state,
                onLoadMore = onLoadMore,
                onRequestApprove = onRequestApprove
            )
        }
    }
}

@Composable
private fun ColumnScope.ProjectsContent(
    state: FacultyProjectsUiState,
    onLoadMore: () -> Unit,
    onRequestApprove: (String) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                top = AppSpacing.sm,
                bottom = AppSpacing.lg
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.projects.forEach { project ->
            ProjectCard(
                project = project,
                isApproving = state.approvingId == project.id,
                onRequestApprove = onRequestApprove
            )
        }

        if (state.hasMore) {
            Text(
                text = appString(R.string.fac_projects_load_more),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onLoadMore)
                    .padding(vertical = 8.dp)
            )
        }
    }
}

/** كارت مشروع واحد: العنوان، الطلاب، الترم، شارة الحالة، شريط التقدّم، وأمر الاعتماد. */
@Composable
private fun ProjectCard(
    project: FacultyProject,
    isApproving: Boolean,
    onRequestApprove: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card, shape)
            .border(width = 1.dp, color = palette.line, shape = shape)
            .padding(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    fontSize = 13.5.sp,
                    lineHeight = 18.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = appString(
                        R.string.fac_project_students,
                        project.students.joinToString("، ")
                    ),
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkTertiary
                )
                Text(
                    text = project.term,
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                    color = palette.inkQuaternary
                )
            }
            AppStatusPill(
                text = project.status.label(),
                tone = when (project.status) {
                    FacultyProjectStatus.IN_PROGRESS -> AppPillTone.INFO
                    FacultyProjectStatus.COMPLETED -> AppPillTone.OK
                }
            )
        }

        ProjectProgress(
            percent = project.progressPercent,
            modifier = Modifier.padding(top = 10.dp)
        )

        if (project.status == FacultyProjectStatus.IN_PROGRESS) {
            AppButton(
                text = appString(R.string.fac_project_approve),
                onClick = { onRequestApprove(project.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small,
                enabled = !isApproving
            )
        }
    }
}

/** شريط التقدّم `.prog`: مسار ٤dp بحواف ٢، والجزء الممتد بلون `--blue`. */
@Composable
private fun ProjectProgress(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val fraction = (percent.coerceIn(0, 100)) / 100f

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDimens.progressTrackHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.paperSecondary)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(AppDimens.progressTrackHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.primary)
            )
        }
        Text(
            text = appString(R.string.fac_project_progress, percent.coerceIn(0, 100)),
            fontSize = 10.sp,
            color = palette.inkQuaternary,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** حوار تأكيد اعتماد الإنجاز — الفعل بيقفل المشروع على الطلاب. */
@Composable
private fun FacultyApproveDialog(
    projectTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(R.string.fac_approve_dialog_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
        },
        text = {
            Text(
                text = appString(R.string.fac_approve_dialog_body, projectTitle),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = palette.inkSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = appString(R.string.fac_project_approve),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.set_dialog_cancel),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkTertiary
                )
            }
        }
    )
}

@Composable
private fun FacultyProjectStatus.label(): String = appString(
    when (this) {
        FacultyProjectStatus.IN_PROGRESS -> R.string.fac_project_status_progress
        FacultyProjectStatus.COMPLETED -> R.string.fac_project_status_done
    }
)
