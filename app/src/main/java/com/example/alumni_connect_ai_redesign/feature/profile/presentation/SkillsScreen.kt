package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel

/**
 * شاشة ٣١ — المهارات.
 *
 * كل صف فيه الاسم والمستوى وسنوات الخبرة، وجنبه زر تعديل وزر حذف. الإضافة من
 * زر الشريط العلوي أو الزرار الكبير تحت القائمة، والتعديل والحذف من الصف نفسه.
 */
@Composable
fun SkillsScreenRoute(
    viewModel: SkillsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val noticeText: String? = when (state.notice) {
        SkillsNotice.ADDED -> appString(R.string.skills_item_saved)
        SkillsNotice.UPDATED -> appString(R.string.prof_saved)
        SkillsNotice.DELETED -> appString(R.string.skills_deleted)
        null -> null
    }

    LaunchedEffect(noticeText) {
        if (noticeText == null) return@LaunchedEffect
        Toast.makeText(context, noticeText, Toast.LENGTH_SHORT).show()
        viewModel.onNoticeShown()
    }

    SkillsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onAddClick = viewModel::onAddClick,
        onEditClick = viewModel::onEditClick,
        onDeleteClick = viewModel::onDeleteClick
    )

    state.editor?.let { editor ->
        SkillEditorDialog(
            title = if (editor.isEditing) {
                appString(R.string.skills_edit)
            } else {
                appString(R.string.skills_add)
            },
            name = editor.name,
            level = editor.level,
            years = editor.years,
            nameError = editor.nameError,
            yearsError = editor.yearsError,
            confirmLabel = if (editor.isEditing) {
                appString(R.string.pf_dialog_save)
            } else {
                appString(R.string.pf_dialog_confirm)
            },
            onNameChange = viewModel::onNameChange,
            onLevelChange = viewModel::onLevelChange,
            onYearsChange = viewModel::onYearsChange,
            onDismiss = viewModel::onEditorDismiss,
            onConfirm = viewModel::onEditorConfirm
        )
    }

    state.deleteTarget?.let { target ->
        ProfileConfirmDialog(
            title = appString(R.string.skills_delete),
            body = appString(R.string.skills_delete_body, target.name),
            confirmLabel = appString(R.string.skills_delete),
            onDismiss = viewModel::onDeleteDismiss,
            onConfirm = viewModel::onDeleteConfirm
        )
    }
}

@Composable
fun SkillsScreen(
    state: SkillsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Skill) -> Unit,
    onDeleteClick: (Skill) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.skills_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back),
            trailing = {
                ProfileIconButton(
                    icon = R.drawable.ic_plus,
                    contentDescription = appString(R.string.skills_add),
                    onClick = onAddClick
                )
            }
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
                    icon = R.drawable.ic_star,
                    title = appString(R.string.skills_empty),
                    body = appString(R.string.skills_empty_body),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = AppSpacing.screenGutter)
                )

                else -> SkillsContent(
                    state = state,
                    onAddClick = onAddClick,
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick
                )
            }
        }
    }
}

@Composable
private fun SkillsContent(
    state: SkillsUiState,
    onAddClick: () -> Unit,
    onEditClick: (Skill) -> Unit,
    onDeleteClick: (Skill) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        Text(
            text = appString(R.string.skills_lede),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 21.25.sp
            ),
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 2.dp)
        )

        val shape = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .clip(shape)
                .background(palette.card)
                .border(1.dp, palette.line, shape)
                .padding(horizontal = 13.dp)
        ) {
            state.items.forEachIndexed { index, skill ->
                SkillRow(
                    skill = skill,
                    showDivider = index != state.items.lastIndex,
                    onEdit = { onEditClick(skill) },
                    onDelete = { onDeleteClick(skill) }
                )
            }
        }

        AppButton(
            text = appString(R.string.skills_add),
            onClick = onAddClick,
            variant = AppButtonVariant.Secondary,
            fillMaxWidth = true,
            modifier = Modifier.padding(top = 14.dp),
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_plus),
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        ProfileHint(
            text = appString(R.string.skills_hint),
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (state.actionError != null) {
            AppBanner(
                text = appString(state.actionError.messageRes()),
                icon = R.drawable.ic_error_circle,
                tone = AppBannerTone.BAD,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

/** صف مهارة: الاسم والمستوى وسنوات الخبرة + تعديل وحذف. */
@Composable
private fun SkillRow(
    skill: Skill,
    showDivider: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = skill.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.9.sp
                    ),
                    color = palette.ink
                )
                Text(
                    text = appString(
                        R.string.skills_meta,
                        skillLevelLabel(skill.level),
                        skill.years
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }

            SkillActionButton(
                icon = R.drawable.ic_edit,
                description = appString(R.string.skills_edit),
                tint = palette.inkSecondary,
                onClick = onEdit
            )
            Spacer(modifier = Modifier.size(2.dp))
            SkillActionButton(
                icon = R.drawable.ic_trash,
                description = appString(R.string.skills_delete),
                tint = palette.error,
                onClick = onDelete
            )
        }

        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = AppTokens.Line2)
        }
    }
}

/**
 * زر أيقونة صغير (`.btn.sm.ghost`) بمساحة لمس ٤٨dp.
 *
 * التصميم بيرسمه ٣٢dp وده أقل من الحد الأدنى للمس، فبنسيب الشكل ٣٢dp جوه
 * مساحة ٤٨dp.
 */
@Composable
private fun SkillActionButton(
    icon: Int,
    description: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
