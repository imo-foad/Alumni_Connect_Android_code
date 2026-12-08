package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CompanyFieldError

/** إنشاء شركة (٤١): من غير تبويبات، وبيرجع للوحة بعد النجاح. */
@Composable
fun CompanyCreateScreenRoute(
    viewModel: CompanyCreateViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyEvents(viewModel.events) { event, _ ->
        when (event) {
            CompanyCreateEvent.Created -> onCreated()
        }
    }
    CompanyCreateScreen(
        state = state,
        onBack = onBack,
        onName = viewModel::onNameChange,
        onDescription = viewModel::onDescriptionChange,
        onWebsite = viewModel::onWebsiteChange,
        onSubmit = viewModel::submit
    )
}

@Composable
fun CompanyCreateScreen(
    state: CompanyCreateUiState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onDescription: (String) -> Unit,
    onWebsite: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val palette = LocalAppPalette.current
    CompanyScreenFrame(
        title = appString(R.string.co_create_title),
        onBack = onBack,
        isLoading = false,
        error = null,
        onRetry = {},
        backIcon = R.drawable.ic_close,
        bottomBar = {
            AppActionBar {
                AppButton(
                    text = appString(R.string.co_cancel),
                    onClick = onBack,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = appString(R.string.co_create_submit),
                    onClick = onSubmit,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    ) {
        state.error?.let {
            AppBanner(text = appString(it.messageRes()), icon = R.drawable.ic_alert, tone = AppBannerTone.BAD)
        }
        val nameMissing = CompanyFieldError.NAME_REQUIRED in state.fieldErrors
        AppTextField(
            value = state.draft.name,
            onValueChange = onName,
            label = appString(R.string.co_f_name),
            optionalLabel = appString(if (nameMissing) R.string.co_tag_missing else R.string.co_tag_required),
            placeholder = appString(R.string.co_f_name_ph),
            errorMessage = if (nameMissing) appString(R.string.co_err_name) else null,
            enabled = !state.isSubmitting
        )
        AppTextField(
            value = state.draft.description,
            onValueChange = onDescription,
            label = appString(R.string.co_f_desc),
            placeholder = appString(R.string.co_f_desc_ph),
            singleLine = false,
            inputHeight = 96.dp,
            enabled = !state.isSubmitting
        )
        val websiteInvalid = CompanyFieldError.WEBSITE_INVALID in state.fieldErrors
        AppTextField(
            value = state.draft.website,
            onValueChange = onWebsite,
            label = appString(R.string.co_f_website),
            optionalLabel = appString(R.string.co_tag_optional),
            placeholder = "https://",
            errorMessage = if (websiteInvalid) appString(R.string.co_err_website) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            textAlign = TextAlign.Left,
            enabled = !state.isSubmitting,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_globe),
                    contentDescription = null,
                    tint = palette.inkQuaternary,
                    modifier = Modifier.size(16.dp)
                )
            }
        )
        AppBanner(text = appString(R.string.co_create_banner), icon = R.drawable.ic_shield)
    }
}
