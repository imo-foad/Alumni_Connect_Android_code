package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CareerEntry
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory

/**
 * شاشة ٣٢ — المسار الوظيفي.
 *
 * كارت الوظيفة الحالية (أو "لا توجد وظيفة حالية" مع الحالة)، وبعده السجل،
 * ولافتة بتوضّح إن السجلات مش بتتحذف وإن تحديث الحالية بيحفظ السابقة.
 */
@Composable
fun CareerScreenRoute(
    viewModel: CareerViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.notice) {
        if (!state.notice) return@LaunchedEffect
        Toast.makeText(
            context,
            context.getString(R.string.career_saved),
            Toast.LENGTH_SHORT
        ).show()
        viewModel.onNoticeShown()
    }

    CareerScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onAddCurrentClick = viewModel::onAddCurrentClick,
        onAddPastClick = viewModel::onAddPastClick
    )

    if (state.dialogOpen) {
        ProfileFormDialog(
            title = appString(R.string.career_add_current),
            fields = listOf(
                ProfileFormField(label = appString(R.string.career_job_title)),
                ProfileFormField(label = appString(R.string.career_org)),
                ProfileFormField(
                    label = appString(R.string.career_start_year),
                    numeric = true
                )
            ),
            confirmLabel = appString(R.string.pf_dialog_save),
            onDismiss = viewModel::onDialogDismiss,
            onConfirm = viewModel::onDialogConfirm
        )
    }

    if (state.pastRoleDialogOpen) {
        ProfileFormDialog(
            title = appString(R.string.career_add_past),
            fields = listOf(
                ProfileFormField(label = appString(R.string.career_job_title)),
                ProfileFormField(label = appString(R.string.career_org)),
                ProfileFormField(
                    label = appString(R.string.career_start_year),
                    numeric = true
                ),
                ProfileFormField(
                    label = appString(R.string.career_end_year),
                    numeric = true
                )
            ),
            confirmLabel = appString(R.string.pf_dialog_save),
            onDismiss = viewModel::onPastDialogDismiss,
            onConfirm = viewModel::onPastDialogConfirm
        )
    }
}

@Composable
fun CareerScreen(
    state: CareerUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddCurrentClick: () -> Unit,
    onAddPastClick: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.career_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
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

                state.history != null -> CareerContent(
                    history = state.history,
                    hasHistory = state.hasHistory,
                    actionError = state.actionError?.let { appString(it.messageRes()) },
                    onAddCurrentClick = onAddCurrentClick,
                    onAddPastClick = onAddPastClick
                )
            }
        }
    }
}

@Composable
private fun CareerContent(
    history: CareerHistory,
    hasHistory: Boolean,
    actionError: String?,
    onAddCurrentClick: () -> Unit,
    onAddPastClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        AppSectionLabel(
            text = appString(R.string.career_current_label),
            topPadding = 4.dp
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.card)
                .border(1.dp, palette.line, shape)
                .padding(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = history.current?.title
                            ?: appString(R.string.career_none),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = history.current?.organization
                            ?: appString(
                                R.string.career_status_line,
                                employmentStatusLabel(history.employmentStatus)
                            ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                AppStatusPill(
                    text = if (history.current == null) {
                        appString(R.string.career_unspecified)
                    } else {
                        employmentStatusLabel(history.employmentStatus)
                    },
                    tone = if (history.current == null) {
                        AppPillTone.NEUTRAL
                    } else {
                        AppPillTone.OK
                    }
                )
            }

            AppButton(
                text = appString(R.string.career_add_current),
                onClick = onAddCurrentClick,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small,
                modifier = Modifier.padding(top = 10.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )

            AppButton(
                text = appString(R.string.career_add_past),
                onClick = onAddPastClick,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small,
                modifier = Modifier.padding(top = 8.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )
        }

        AppSectionLabel(text = appString(R.string.career_history_label))

        if (!hasHistory) {
            AppEmptyState(
                icon = R.drawable.ic_brief,
                title = appString(R.string.career_empty),
                body = appString(R.string.career_empty_body),
                modifier = Modifier.padding(vertical = 14.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(1.dp, palette.line, shape)
                    .padding(horizontal = 13.dp)
            ) {
                history.entries.forEachIndexed { index, entry ->
                    CareerEntryRow(
                        entry = entry,
                        showDivider = index != history.entries.lastIndex
                    )
                }
            }
        }

        AppBanner(
            text = appString(R.string.career_banner),
            icon = R.drawable.ic_lock,
            tone = AppBannerTone.QUIET,
            modifier = Modifier.padding(top = 12.dp)
        )

        if (actionError != null) {
            AppBanner(
                text = actionError,
                icon = R.drawable.ic_error_circle,
                tone = AppBannerTone.BAD,
                modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
            )
        } else {
            Spacer(modifier = Modifier.size(14.dp))
        }
    }
}

/** سطر سجل: مربع بحرف الجهة، المسمى، الجهة، والسنوات (لاتيني). */
@Composable
private fun CareerEntryRow(entry: CareerEntry, showDivider: Boolean) {
    val palette = LocalAppPalette.current

    AppListRow(
        title = entry.title,
        subtitle = entry.organization,
        leading = {
            Box(
                modifier = Modifier
                    .size(AppDimens.avatarSmallSize)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.paperSecondary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entry.initial,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkSecondary
                )
            }
        },
        trailing = {
            Text(
                text = if (entry.endYear == null) {
                    appString(R.string.career_years_open, entry.startYear)
                } else {
                    appString(R.string.career_years, entry.startYear, entry.endYear)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 14.sp
                ),
                color = palette.inkTertiary
            )
        },
        showDivider = showDivider
    )
}
