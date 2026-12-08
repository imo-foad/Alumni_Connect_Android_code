package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode

/**
 * شاشة ٣٠ — الملف المهني (بيانات وتفضيلات).
 *
 * الأكاديمي للقراءة، والحالة الوظيفية والموقع بيفتحوا منتقي، وتفضيلات العمل
 * شرائح متعددة. شريط الإجراءات مثبّت تحت: إلغاء وحفظ التغييرات.
 */
@Composable
fun ProfessionalScreenRoute(
    viewModel: ProfessionalViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.savedNotice) {
        if (!state.savedNotice) return@LaunchedEffect
        Toast.makeText(
            context,
            context.getString(R.string.prof_saved),
            Toast.LENGTH_SHORT
        ).show()
        viewModel.onSavedNoticeShown()
    }

    ProfessionalScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenStatusDialog = viewModel::onOpenStatusDialog,
        onOpenLocationDialog = viewModel::onOpenLocationDialog,
        onDismissDialog = viewModel::onDismissDialog,
        onStatusSelected = viewModel::onStatusSelected,
        onLocationChanged = viewModel::onLocationChanged,
        onToggleMode = viewModel::onToggleMode,
        onSave = viewModel::onSave,
        onCancel = {
            viewModel.onCancel()
            onBack()
        }
    )
}

@Composable
fun ProfessionalScreen(
    state: ProfessionalUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenStatusDialog: () -> Unit,
    onOpenLocationDialog: () -> Unit,
    onDismissDialog: () -> Unit,
    onStatusSelected: (EmploymentStatus) -> Unit,
    onLocationChanged: (String) -> Unit,
    onToggleMode: (WorkMode) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.prof_title),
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

                state.profile != null -> ProfessionalContent(
                    state = state,
                    profile = state.profile,
                    onOpenStatusDialog = onOpenStatusDialog,
                    onOpenLocationDialog = onOpenLocationDialog,
                    onToggleMode = onToggleMode
                )
            }
        }

        if (state.profile != null) {
            AppActionBar {
                AppButton(
                    text = appString(R.string.prof_cancel),
                    onClick = onCancel,
                    variant = AppButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(AppSpacing.smPlus))
                AppButton(
                    text = appString(R.string.prof_save),
                    onClick = onSave,
                    enabled = state.canSave,
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    }

    when (state.dialog) {
        ProfessionalDialog.STATUS -> ProfileChoiceDialog(
            title = appString(R.string.prof_employment),
            options = EmploymentStatus.entries.map { status ->
                employmentStatusLabel(status)
            },
            selectedIndex = EmploymentStatus.entries.indexOf(state.statusDraft),
            onDismiss = onDismissDialog,
            onSelect = { index -> onStatusSelected(EmploymentStatus.entries[index]) }
        )

        ProfessionalDialog.LOCATION -> ProfileFormDialog(
            title = appString(R.string.prof_location),
            fields = listOf(
                ProfileFormField(
                    label = appString(R.string.prof_location),
                    initial = state.locationDraft
                )
            ),
            confirmLabel = appString(R.string.pf_dialog_save),
            onDismiss = onDismissDialog,
            onConfirm = { values -> onLocationChanged(values.first()) }
        )

        ProfessionalDialog.NONE -> Unit
    }
}

@Composable
private fun ProfessionalContent(
    state: ProfessionalUiState,
    profile: ProfessionalProfile,
    onOpenStatusDialog: () -> Unit,
    onOpenLocationDialog: () -> Unit,
    onToggleMode: (WorkMode) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        val shape = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clip(shape)
                .background(palette.card)
                .border(1.dp, palette.line, shape)
                .padding(horizontal = 13.dp)
        ) {
            ProfileValueRow(
                label = appString(R.string.prof_field_college),
                value = profile.academic.college
            )
            ProfileValueRow(
                label = appString(R.string.prof_field_department),
                value = profile.academic.department
            )
            ProfileValueRow(
                label = appString(R.string.prof_field_major),
                value = profile.academic.major
            )
            // سنة ٠ معناها مفيش سنة (حساب هيئة تدريس) — بنعرض شرطة بدل الصفر.
            ProfileValueRow(
                label = appString(R.string.prof_field_year),
                value = if (profile.academic.graduationYear > 0) {
                    profile.academic.graduationYear.toString()
                } else {
                    "—"
                },
                mono = true
            )
            ProfileValueRow(
                label = appString(R.string.prof_field_degree),
                value = profile.academic.degree,
                showDivider = false
            )
        }

        ProfileChoiceField(
            label = appString(R.string.prof_employment),
            value = employmentStatusLabel(state.statusDraft),
            onClick = onOpenStatusDialog,
            modifier = Modifier.padding(top = 14.dp)
        )

        ProfileChoiceField(
            label = appString(R.string.prof_location),
            value = state.locationDraft,
            onClick = onOpenLocationDialog,
            leadingIcon = R.drawable.ic_pin,
            modifier = Modifier.padding(top = 13.dp)
        )

        AppSectionLabel(
            text = appString(R.string.prof_prefs),
            topPadding = 16.dp,
            bottomPadding = 8.dp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WorkMode.entries.forEach { mode ->
                val selected = state.modesDraft.contains(mode)
                // الشريحة ٣٦dp جوه مساحة لمس ٤٨dp.
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(
                            role = Role.Checkbox,
                            onClick = { onToggleMode(mode) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AppChip(text = workModeLabel(mode), active = selected)
                }
            }
        }

        ProfileHint(
            text = appString(R.string.prof_prefs_hint),
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (state.modesDraft.isEmpty()) {
            AppBanner(
                text = appString(R.string.pf_required),
                icon = R.drawable.ic_alert,
                tone = AppBannerTone.BAD,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        if (state.saveError != null) {
            AppBanner(
                text = appString(state.saveError.messageRes()),
                icon = R.drawable.ic_error_circle,
                tone = AppBannerTone.BAD,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(86.dp))
    }
}
