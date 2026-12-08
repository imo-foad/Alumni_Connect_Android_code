package com.example.alumni_connect_ai_redesign.feature.apply.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppConsentRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStep
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStepState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSteps
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.feature.apply.domain.ApplyFieldError
import com.example.alumni_connect_ai_redesign.feature.apply.domain.ApplyValidation

/**
 * شاشة ١٢ — الخطوة الأولى من التقديم: اختيار السيرة والملاحظة والإقرار.
 *
 * النجاح بيرجّع معرّف الطلب لـ [onSubmitted] عشان الملاحة تروح لشاشة ١٣
 * وتحطّها مكان شاشة التقديم في الـ back stack.
 */
@Composable
fun ApplyScreenRoute(
    viewModel: ApplyViewModel,
    onCancel: () -> Unit,
    onSubmitted: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ApplyEvent.Submitted -> onSubmitted(event.applicationId)
            }
        }
    }

    ApplyScreen(
        state = state,
        onCvSelected = viewModel::onCvSelected,
        onNoteChange = viewModel::onNoteChange,
        onConsentChange = viewModel::onConsentChange,
        onSubmit = viewModel::submit,
        onRetry = viewModel::retry,
        onCancel = onCancel
    )
}

@Composable
fun ApplyScreen(
    state: ApplyUiState,
    onCvSelected: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = LocalAppPalette.current
    val loadError = state.loadError

    // العنوان بيتبع نوع الفرصة: وظيفة / تدريب داخلي / برنامج تدريبي.
    // قبل ما يوصل الملخص بنستخدم العنوان العام "التقديم".
    val target = state.target
    val titleRes = if (target != null) target.kind.applyTitleRes() else R.string.apply_title_generic

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(titleRes),
            onBack = onCancel,
            backDescription = appString(R.string.action_back),
            backIcon = R.drawable.ic_close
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

            loadError != null -> AppErrorView(
                error = loadError,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)
                ) {
                    AppSteps(
                        steps = listOf(
                            AppStep(appString(R.string.apply_step_data), AppStepState.CURRENT),
                            AppStep(appString(R.string.apply_step_review)),
                            AppStep(appString(R.string.apply_step_done))
                        )
                    )

                    state.target?.let { target ->
                        ApplySummaryCard(target = target)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ApplySectionHeader(
                        title = appString(R.string.apply_cv_section),
                        badge = appString(R.string.apply_cv_optional)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = appString(R.string.apply_cv_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = palette.inkTertiary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    if (state.hasCvLibrary) {
                        state.cvDocuments.forEach { document ->
                            ApplyCvOption(
                                document = document,
                                selected = state.selectedCvId == document.id,
                                onSelect = { onCvSelected(document.id) }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    } else {
                        Text(
                            text = appString(R.string.apply_cv_empty),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 18.sp
                            ),
                            color = palette.inkSecondary
                        )
                    }

                    if (ApplyFieldError.CV_REQUIRED in state.errors) {
                        Text(
                            text = appString(R.string.apply_error_cv_required),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AppTextField(
                        value = state.note,
                        onValueChange = onNoteChange,
                        label = appString(R.string.apply_note_label),
                        placeholder = appString(R.string.apply_note_placeholder),
                        optionalLabel = appString(R.string.apply_optional),
                        errorMessage = if (ApplyFieldError.NOTE_TOO_LONG in state.errors) {
                            appString(R.string.apply_error_note_long, ApplyValidation.NOTE_MAX_LENGTH)
                        } else {
                            null
                        },
                        singleLine = false,
                        inputHeight = 66.dp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    AppConsentRow(
                        text = appString(R.string.apply_consent),
                        checked = state.consentAccepted,
                        onCheckedChange = onConsentChange
                    )

                    if (ApplyFieldError.CONSENT_REQUIRED in state.errors) {
                        Text(
                            text = appString(R.string.apply_error_consent),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.error,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    state.submitError?.let { error ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = appString(error.messageRes()),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.error
                        )
                    }
                }

                AppActionBar(modifier = Modifier.screenBottomInset()) {
                    AppButton(
                        text = appString(R.string.apply_cancel),
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        variant = AppButtonVariant.Secondary
                    )
                    AppButton(
                        text = appString(R.string.apply_review_submit),
                        onClick = onSubmit,
                        modifier = Modifier.weight(1.6f),
                        variant = AppButtonVariant.Primary,
                        enabled = state.canSubmit
                    )
                }
            }
        }
    }
}
