package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStrip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStripItem
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestion
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel

/**
 * شاشة ٢٢ — اقتراحات السيرة.
 *
 * تبويبات بالعدد لكل نوع، لافتة بتوضّح إن الاقتراحات معلّقة لحد المراجعة،
 * وكارت لكل اقتراح فيه قبول/رفض. زرار التأكيد بيبعت الأمر ويرجع للقائمة.
 */
@Composable
fun CvSuggestionsScreenRoute(
    viewModel: CvSuggestionsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val confirmedCount = state.confirmedCount
    LaunchedEffect(confirmedCount) {
        if (confirmedCount != null) {
            onBack()
        }
    }

    CvSuggestionsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onTypeSelected = viewModel::onTypeSelected,
        onDecide = viewModel::onDecide,
        onConfirm = viewModel::onConfirm,
        onEdit = viewModel::onEditRequested,
        onEditorChange = viewModel::onEditorChange,
        onEditorDismiss = viewModel::onEditorDismiss,
        onEditorSave = viewModel::onEditorSave
    )
}

@Composable
fun CvSuggestionsScreen(
    state: CvSuggestionsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onTypeSelected: (CvSuggestionType) -> Unit,
    onDecide: (String, CvSuggestionDecision) -> Unit,
    onConfirm: () -> Unit,
    onEdit: (String) -> Unit,
    onEditorChange: (CvEditorState) -> Unit,
    onEditorDismiss: () -> Unit,
    onEditorSave: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val set = state.set

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.cvs_title),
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

            set != null -> CvSuggestionsContent(
                state = state,
                set = set,
                onTypeSelected = onTypeSelected,
                onDecide = onDecide,
                onConfirm = onConfirm,
                onEdit = onEdit
            )

            else -> Box(modifier = Modifier.weight(1f))
        }
    }

    state.editor?.let { editor ->
        CvSuggestionEditorDialog(
            editor = editor,
            onEditorChange = onEditorChange,
            onDismiss = onEditorDismiss,
            onSave = onEditorSave
        )
    }
}

@Composable
private fun ColumnScope.CvSuggestionsContent(
    state: CvSuggestionsUiState,
    set: CvSuggestionSet,
    onTypeSelected: (CvSuggestionType) -> Unit,
    onDecide: (String, CvSuggestionDecision) -> Unit,
    onConfirm: () -> Unit,
    onEdit: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val actionError = state.actionError

    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
        ) {
            CvSuggestionTabs(
                selected = state.selectedType,
                set = set,
                onSelect = onTypeSelected
            )

            AppBanner(
                text = appString(R.string.cvs_banner, set.fileName),
                icon = R.drawable.ic_alert,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            if (state.isEmpty) {
                Text(
                    text = appString(R.string.cvs_empty),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                state.visible.forEachIndexed { index, suggestion ->
                    if (index > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    CvSuggestionCard(
                        suggestion = suggestion,
                        enabled = !state.isDeciding,
                        onDecide = onDecide,
                        onEdit = onEdit
                    )
                }
            }

            if (actionError != null) {
                AppBanner(
                    text = appString(actionError.cvMessageRes()),
                    icon = R.drawable.ic_error_circle,
                    tone = AppBannerTone.BAD,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        AppActionBar(modifier = Modifier.screenBottomInset()) {
            AppButton(
                text = appString(R.string.cvs_confirm, state.pendingCount),
                onClick = onConfirm,
                enabled = !state.isConfirming,
                fillMaxWidth = true
            )
        }
    }
}

/** تبويبات النوع بالعدد (`.tabs.mini`) — بترسم بـ [AppTabStrip] المشترك. */
@Composable
private fun CvSuggestionTabs(
    selected: CvSuggestionType,
    set: CvSuggestionSet,
    onSelect: (CvSuggestionType) -> Unit
) {
    AppTabStrip(
        items = CvSuggestionType.entries.map { type ->
            AppTabStripItem(
                label = appString(type.tabLabelRes(), set.countOf(type)),
                selected = type == selected,
                onClick = { onSelect(type) }
            )
        },
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
        fontSize = 11.5.sp,
        itemSpacing = 14.dp,
        labelBottomPadding = 7.dp
    )
}

/** كارت اقتراح: العنوان والتصنيف على الشمال، وقبول/رفض على اليمين. */
@Composable
private fun CvSuggestionCard(
    suggestion: CvSuggestion,
    enabled: Boolean,
    onDecide: (String, CvSuggestionDecision) -> Unit,
    onEdit: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(12.dp)
    val accepted = suggestion.decision == CvSuggestionDecision.ACCEPTED
    val rejected = suggestion.decision == CvSuggestionDecision.REJECTED

    // النوع مصرّح بيه صريح عشان لامبدا @Composable تتحلّ من غير لبس.
    val acceptIcon: (@Composable () -> Unit)? = if (accepted) {
        {
            Icon(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = null,
                tint = palette.card,
                modifier = Modifier.size(13.dp)
            )
        }
    } else {
        null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.5.sp
                ),
                color = palette.ink
            )
            Text(
                text = suggestion.detail ?: appString(suggestion.type.monoLabelRes()),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontFamily = AppFontFamily.mono,
                    letterSpacing = 0.9.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (suggestion.type == CvSuggestionType.SKILL) {
                Text(
                    text = appString(
                        R.string.cvs_level_value,
                        appString(cvSkillLevelLabelRes(suggestion.fields.level ?: SkillLevel.BEGINNER))
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = AppFontFamily.mono,
                        letterSpacing = 0.9.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (suggestion.needsReview) {
                Text(
                    text = appString(R.string.cvs_needs_review),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = AppTokens.Clay,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(
                        role = Role.Button,
                        onClick = { onEdit(suggestion.id) }
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = appString(R.string.cvs_edit),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = AppTokens.Clay
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                text = appString(R.string.cvs_accept),
                onClick = { onDecide(suggestion.id, CvSuggestionDecision.ACCEPTED) },
                size = AppButtonSize.Small,
                variant = if (accepted) AppButtonVariant.Primary else AppButtonVariant.Secondary,
                enabled = enabled,
                leadingIcon = acceptIcon
            )

            AppButton(
                text = appString(R.string.cvs_reject),
                onClick = { onDecide(suggestion.id, CvSuggestionDecision.REJECTED) },
                size = AppButtonSize.Small,
                variant = if (rejected) AppButtonVariant.Primary else AppButtonVariant.Secondary,
                enabled = enabled
            )
        }
    }
}
