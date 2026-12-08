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
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobFieldError

/** نموذج وظيفة المنصة. مفيش إطار له: عنوان ووصف، "حفظ كمسودة" و"نشر". */
@Composable
fun AdminJobFormScreenRoute(
    viewModel: AdminJobFormViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdminEvents(viewModel.events) { event, toast ->
        when (event) {
            is AdminJobFormEvent.Saved -> {
                toast(if (event.published) R.string.ad_jobform_published else R.string.ad_jobform_saved)
                onSaved()
            }
            is AdminJobFormEvent.Failed -> toast(event.error.messageRes())
        }
    }
    AdminJobFormScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onTitle = viewModel::onTitle,
        onDescription = viewModel::onDescription,
        onSave = viewModel::save
    )
}

@Composable
fun AdminJobFormScreen(
    state: AdminJobFormUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onTitle: (String) -> Unit,
    onDescription: (String) -> Unit,
    onSave: (Boolean) -> Unit
) {
    AdminScreenFrame(
        title = appString(if (state.isEdit) R.string.ad_jobform_edit_title else R.string.ad_jobform_new_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        bottomBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                AppButton(
                    text = appString(R.string.ad_jobform_draft),
                    onClick = { onSave(false) },
                    variant = AppButtonVariant.Secondary,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = appString(R.string.ad_jobform_publish),
                    onClick = { onSave(true) },
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        AppTextField(
            value = state.draft.title,
            onValueChange = onTitle,
            label = appString(R.string.ad_jobform_title),
            errorMessage = if (PlatformJobFieldError.TITLE_REQUIRED in state.fieldErrors) {
                appString(R.string.ad_jobform_err_title)
            } else {
                null
            },
            enabled = !state.isSaving
        )
        AppTextField(
            value = state.draft.description,
            onValueChange = onDescription,
            label = appString(R.string.ad_jobform_desc),
            errorMessage = if (PlatformJobFieldError.DESCRIPTION_REQUIRED in state.fieldErrors) {
                appString(R.string.ad_jobform_err_desc)
            } else {
                null
            },
            singleLine = false,
            inputHeight = 140.dp,
            enabled = !state.isSaving
        )
        AdminHint(text = appString(R.string.ad_jobs_hint))
    }
}
