package com.example.alumni_connect_ai_redesign.feature.credentials.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStrip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStripItem
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.model.Project

/**
 * شاشة الشهادات والدورات (تبويبين من الإطار ٣٣).
 *
 * التصميم بيرسم أربع تبويبات؛ اللي اتنفّذ هنا الشهادات والدورات لأنهم اللي
 * ليهم إدخال يدوي مطلوب. المشاريع والإنجازات لسه.
 */
@Composable
fun CredentialsScreenRoute(
    viewModel: CredentialsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CredentialsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelectTab = viewModel::selectTab,
        onAdd = { tab ->
            viewModel.openDialog(
                when (tab) {
                    CredentialTab.PROJECTS -> CredentialDialog.PROJECT
                    CredentialTab.CERTIFICATIONS -> CredentialDialog.CERTIFICATION
                    CredentialTab.COURSES -> CredentialDialog.COURSE
                }
            )
        },
        onDeleteProject = viewModel::requestDeleteProject,
        onDeleteCertification = viewModel::requestDeleteCertification,
        onDeleteCourse = viewModel::requestDeleteCourse,
        pendingDelete = state.pendingDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::dismissDelete
    )

    when (state.dialog) {
        CredentialDialog.NONE -> Unit

        CredentialDialog.PROJECT -> CredentialFormDialog(
            title = appString(R.string.credentials_add_project),
            firstLabel = appString(R.string.credentials_project_title),
            secondLabel = appString(R.string.credentials_project_description),
            thirdLabel = appString(R.string.credentials_project_link),
            thirdDigitsOnly = false,
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmProject
        )

        CredentialDialog.CERTIFICATION -> CredentialFormDialog(
            title = appString(R.string.credentials_add_cert),
            firstLabel = appString(R.string.credentials_cert_title),
            secondLabel = appString(R.string.credentials_issuer),
            thirdLabel = appString(R.string.credentials_year),
            thirdDigitsOnly = true,
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmCertification
        )

        CredentialDialog.COURSE -> CredentialFormDialog(
            title = appString(R.string.credentials_add_course),
            firstLabel = appString(R.string.credentials_course_title),
            secondLabel = appString(R.string.credentials_provider),
            thirdLabel = appString(R.string.credentials_year),
            thirdDigitsOnly = true,
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmCourse
        )
    }
}

@Composable
fun CredentialsScreen(
    state: CredentialsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectTab: (CredentialTab) -> Unit,
    onAdd: (CredentialTab) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit,
    pendingDelete: PendingDelete?,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.credentials_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
        )

        if (pendingDelete != null) {
            CredentialConfirmDialog(
                onDismiss = onCancelDelete,
                onConfirm = onConfirmDelete
            )
        }

        AppTabStrip(
            items = listOf(
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_projects),
                    selected = state.onProjects,
                    onClick = { onSelectTab(CredentialTab.PROJECTS) }
                ),
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_certs),
                    selected = state.onCertifications,
                    onClick = { onSelectTab(CredentialTab.CERTIFICATIONS) }
                ),
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_courses),
                    selected = state.onCourses,
                    onClick = { onSelectTab(CredentialTab.COURSES) }
                )
            ),
            modifier = Modifier.padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                top = 4.dp,
                bottom = 10.dp
            )
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> AppLoadingIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )

                state.error != null -> AppErrorView(
                    error = state.error,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center)
                )

                state.isEmpty -> AppEmptyState(
                    icon = when (state.tab) {
                        CredentialTab.PROJECTS -> R.drawable.ic_chart
                        CredentialTab.CERTIFICATIONS -> R.drawable.ic_badge
                        CredentialTab.COURSES -> R.drawable.ic_book
                    },
                    title = when (state.tab) {
                        CredentialTab.PROJECTS -> appString(R.string.credentials_empty_projects)
                        CredentialTab.CERTIFICATIONS -> appString(R.string.credentials_empty_certs)
                        CredentialTab.COURSES -> appString(R.string.credentials_empty_courses)
                    },
                    body = appString(R.string.credentials_empty_body)
                )

                else -> CredentialList(
                    state = state,
                    onAdd = onAdd,
                    onDeleteProject = onDeleteProject,
                    onDeleteCertification = onDeleteCertification,
                    onDeleteCourse = onDeleteCourse
                )
            }
        }
    }
}

@Composable
private fun CredentialList(
    state: CredentialsUiState,
    onAdd: (CredentialTab) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        state.actionError?.let { error ->
            Text(
                text = appString(error.messageRes()),
                style = MaterialTheme.typography.bodySmall,
                color = palette.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.card, shape = shape)
                .border(width = 1.dp, color = palette.line, shape = shape)
                .padding(horizontal = 13.dp, vertical = 4.dp)
        ) {
            when (state.tab) {
                CredentialTab.PROJECTS -> state.projects.forEach { project ->
                    CredentialRow(
                        title = project.title,
                        subtitle = projectSubtitle(project),
                        onDelete = { onDeleteProject(project.id) }
                    )
                }

                CredentialTab.CERTIFICATIONS -> state.certifications.forEach { certification ->
                    CredentialRow(
                        title = certification.title,
                        subtitle = subtitleOf(certification.issuer, certification.year),
                        onDelete = { onDeleteCertification(certification.id) }
                    )
                }

                CredentialTab.COURSES -> state.courses.forEach { course ->
                    CredentialRow(
                        title = course.title,
                        subtitle = subtitleOf(course.provider, course.year),
                        onDelete = { onDeleteCourse(course.id) }
                    )
                }
            }
        }

        AppButton(
            text = when (state.tab) {
                CredentialTab.PROJECTS -> appString(R.string.credentials_add_project)
                CredentialTab.CERTIFICATIONS -> appString(R.string.credentials_add_cert)
                CredentialTab.COURSES -> appString(R.string.credentials_add_course)
            },
            onClick = { onAdd(state.tab) },
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.Small,
            enabled = !state.isSaving,
            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
        )
    }
}

/** سطر واحد: العنوان، وتحته الجهة والسنة لو موجودين، وحذف على الشمال. */
@Composable
private fun CredentialRow(
    title: String,
    subtitle: String,
    onDelete: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.ink
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkTertiary
                )
            }
        }

        AppButton(
            text = appString(R.string.credentials_delete),
            onClick = onDelete,
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.Small
        )
    }
}

/** "Google · 2025" أو واحد منهم بس، أو فاضي لو مفيش حاجة. */
private fun subtitleOf(name: String, year: Int?): String {
    val parts = listOfNotNull(name.takeIf { it.isNotBlank() }, year?.toString())
    return parts.joinToString(" ")
}

/** وصف المشروع، أو رابطه لو مفيش وصف، أو فاضي لو مفيش الاتنين. */
private fun projectSubtitle(project: Project): String =
    project.description.takeIf { it.isNotBlank() } ?: project.referenceUrl

/**
 * حوار الإضافة: عنوان (إلزامي)، جهة، وسنة اختيارية.
 *
 * التحقق الرقمي للسنة هنا، والتحقق من العنوان في الـ ViewModel عشان يبقى
 * نفس القاعدة في الاتنين.
 */
@Composable
private fun CredentialFormDialog(
    title: String,
    firstLabel: String,
    secondLabel: String,
    thirdLabel: String,
    thirdDigitsOnly: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val palette = LocalAppPalette.current
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var third by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                AppTextField(
                    value = first,
                    onValueChange = {
                        first = it
                        showError = false
                    },
                    label = firstLabel,
                    isError = showError
                )
                AppTextField(
                    value = second,
                    onValueChange = { second = it },
                    label = secondLabel
                )
                AppTextField(
                    value = third,
                    onValueChange = { typed ->
                        third = if (thirdDigitsOnly) {
                            typed.filter { char -> char.isDigit() }.take(4)
                        } else {
                            typed
                        }
                    },
                    label = thirdLabel
                )
            }
        },
        confirmButton = {
            AppButton(
                text = appString(R.string.pf_dialog_save),
                onClick = {
                    if (first.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(listOf(first, second, third))
                    }
                }
            )
        },
        dismissButton = {
            AppButton(
                text = appString(R.string.pf_dialog_cancel),
                onClick = onDismiss,
                variant = AppButtonVariant.Secondary
            )
        }
    )
}

/** تأكيد الحذف: الحذف مش رجوع فيه، فبناخد موافقة صريحة قبل التنفيذ. */
@Composable
private fun CredentialConfirmDialog(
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
                text = appString(R.string.credentials_delete_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Text(
                text = appString(R.string.credentials_delete_body),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
        },
        confirmButton = {
            AppButton(
                text = appString(R.string.credentials_delete),
                onClick = onConfirm,
                variant = AppButtonVariant.Primary,
                size = AppButtonSize.Small
            )
        },
        dismissButton = {
            AppButton(
                text = appString(R.string.credentials_delete_cancel),
                onClick = onDismiss,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small
            )
        }
    )
}
