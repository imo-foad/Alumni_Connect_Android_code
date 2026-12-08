package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppToggle
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityFieldError
import com.example.alumni_connect_ai_redesign.domain.model.CreatableKinds
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind

/** نموذج الفرصة: إنشاء (٤٦ و٤٧)، تعديل وظيفة، أو عرض فقط. من غير تبويبات. */
@Composable
fun CompanyOpportunityFormScreenRoute(
    viewModel: CompanyOpportunityFormViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyEvents(viewModel.events) { event, toast ->
        toast(
            when (event) {
                CompanyOpportunityFormEvent.SavedDraft -> R.string.co_form_saved_draft
                CompanyOpportunityFormEvent.Published -> R.string.co_opp_published_toast
                CompanyOpportunityFormEvent.Updated -> R.string.co_form_saved
            }
        )
        onDone()
    }
    CompanyOpportunityFormScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onKind = viewModel::onKindChange,
        onTitle = viewModel::onTitleChange,
        onDescription = viewModel::onDescriptionChange,
        onDeadline = viewModel::onDeadlineChange,
        onRequiresCv = viewModel::onRequiresCvChange,
        onSave = viewModel::save,
        onPublish = viewModel::publish
    )
}

@Composable
fun CompanyOpportunityFormScreen(
    state: CompanyOpportunityFormUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onKind: (OpportunityKind) -> Unit,
    onTitle: (String) -> Unit,
    onDescription: (String) -> Unit,
    onDeadline: (String) -> Unit,
    onRequiresCv: (Boolean) -> Unit,
    onSave: () -> Unit,
    onPublish: () -> Unit
) {
    val palette = LocalAppPalette.current
    val mode = state.mode
    val editable = mode != OpportunityFormMode.VIEW && !state.isSubmitting

    CompanyScreenFrame(
        title = appString(
            when (mode) {
                OpportunityFormMode.CREATE -> R.string.co_form_title
                OpportunityFormMode.EDIT -> R.string.co_form_edit_title
                OpportunityFormMode.VIEW -> R.string.co_form_view_title
            }
        ),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.loadError,
        onRetry = onRetry,
        backIcon = R.drawable.ic_close,
        bottomBar = if (mode == OpportunityFormMode.VIEW) {
            null
        } else {
            {
                AppActionBar {
                    AppButton(
                        text = appString(
                            if (mode == OpportunityFormMode.EDIT) R.string.co_form_save_edit else R.string.co_form_save_draft
                        ),
                        onClick = onSave,
                        enabled = state.canSave,
                        variant = AppButtonVariant.Secondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (mode == OpportunityFormMode.CREATE) {
                        AppButton(
                            text = appString(R.string.co_form_publish),
                            onClick = onPublish,
                            enabled = state.canPublish,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    ) {
        state.submitError?.let {
            AppBanner(text = appString(it.messageRes()), icon = R.drawable.ic_alert, tone = AppBannerTone.BAD)
        }
        if (mode == OpportunityFormMode.VIEW) {
            AppBanner(text = appString(R.string.co_form_view_note), icon = R.drawable.ic_lock)
        }

        AppSegmented(
            options = CreatableKinds.map {
                appString(if (it == OpportunityKind.JOB) R.string.co_kind_job else R.string.co_kind_internship)
            },
            selectedIndex = CreatableKinds.indexOf(state.draft.kind).coerceAtLeast(0),
            onSelect = { onKind(CreatableKinds[it]) },
            enabled = mode == OpportunityFormMode.CREATE && !state.isSubmitting
        )

        val titleMissing = CompanyOpportunityFieldError.TITLE_REQUIRED in state.fieldErrors
        AppTextField(
            value = state.draft.title,
            onValueChange = onTitle,
            label = appString(R.string.co_f_title),
            optionalLabel = appString(if (titleMissing) R.string.co_tag_missing else R.string.co_tag_required),
            placeholder = appString(R.string.co_f_title_ph),
            errorMessage = if (titleMissing) appString(R.string.co_err_title) else null,
            enabled = editable
        )
        val descriptionMissing = CompanyOpportunityFieldError.DESCRIPTION_REQUIRED in state.fieldErrors
        AppTextField(
            value = state.draft.description,
            onValueChange = onDescription,
            label = appString(R.string.co_f_opp_desc),
            optionalLabel = appString(if (descriptionMissing) R.string.co_tag_missing else R.string.co_tag_required),
            placeholder = appString(R.string.co_f_opp_desc_ph),
            errorMessage = if (descriptionMissing) appString(R.string.co_err_desc) else null,
            singleLine = false,
            inputHeight = 96.dp,
            enabled = editable
        )
        val deadlineInvalid = CompanyOpportunityFieldError.DEADLINE_INVALID in state.fieldErrors
        AppTextField(
            value = state.draft.deadlineText,
            onValueChange = onDeadline,
            label = appString(R.string.co_f_deadline),
            placeholder = appString(R.string.co_f_deadline_ph),
            errorMessage = if (deadlineInvalid) appString(R.string.co_err_deadline) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            textAlign = TextAlign.Left,
            enabled = editable,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_cal),
                    contentDescription = null,
                    tint = palette.inkQuaternary,
                    modifier = Modifier.size(16.dp)
                )
            }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appString(R.string.co_f_requires_cv),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = appString(R.string.co_f_requires_cv_sub),
                    fontSize = 11.sp,
                    color = palette.inkTertiary
                )
            }
            AppToggle(on = state.draft.requiresCv, onToggle = onRequiresCv, enabled = editable)
        }

        if (mode == OpportunityFormMode.CREATE) {
            if (state.access?.verification?.canPublish == true) {
                AppBanner(text = appString(R.string.co_form_verified_banner), icon = R.drawable.ic_shield)
            } else {
                CompanyHint(text = appString(R.string.co_form_unverified_hint))
            }
        }
    }
}
