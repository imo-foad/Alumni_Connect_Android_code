package com.example.alumni_connect_ai_redesign.feature.settings.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.AppLanguage
import com.example.alumni_connect_ai_redesign.core.localization.LocalAppLanguage
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting

/**
 * شاشة ٣٦ — الإعدادات.
 *
 * ثلاث مجموعات: اللغة (مفتاح عربي/إنجليزي مربوط بتفضيل اللغة المحفوظ)،
 * خصوصية الملف المهني (أربع مفاتيح)، والحساب (طلب حذف + تسجيل خروج).
 * اللغة والخصوصية فعليين؛ التنفيذ الحقيقي للخصوصية على السيرفر لسه مؤقت.
 */
@Composable
fun SettingsScreenRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onSignedOut: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val language = LocalAppLanguage.current

    val noticeText: String? = when (state.notice) {
        SettingsNotice.SAVED -> appString(R.string.set_notice_saved)
        SettingsNotice.SAVE_FAILED -> appString(R.string.set_notice_save_failed)
        SettingsNotice.DELETE_REQUESTED -> appString(R.string.set_notice_delete_sent)
        null -> null
    }

    LaunchedEffect(noticeText) {
        if (noticeText == null) return@LaunchedEffect
        Toast.makeText(context, noticeText, Toast.LENGTH_SHORT).show()
        viewModel.onNoticeShown()
    }

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) onSignedOut()
    }

    SettingsScreen(
        state = state,
        language = language,
        onBack = onBack,
        onRetry = viewModel::retry,
        onLanguageSelected = viewModel::selectLanguage,
        onPrivacyChange = viewModel::setPrivacy,
        onOpenDialog = viewModel::openDialog,
        onDismissDialog = viewModel::dismissDialog,
        onConfirmDeleteAccount = viewModel::confirmDeleteAccount,
        onConfirmSignOut = viewModel::confirmSignOut
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    language: AppLanguage,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onPrivacyChange: (PrivacySetting, Boolean) -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onConfirmSignOut: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val privacy = state.privacy

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.set_title),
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

            else -> SettingsContent(
                privacy = privacy,
                pending = state.pending,
                isArabic = language == AppLanguage.ARABIC,
                onLanguageSelected = onLanguageSelected,
                onPrivacyChange = onPrivacyChange,
                onOpenDialog = onOpenDialog
            )
        }
    }

    if (state.dialog == SettingsDialog.DELETE_ACCOUNT) {
        SettingsConfirmDialog(
            title = appString(R.string.set_delete_dialog_title),
            body = appString(R.string.set_delete_dialog_body),
            confirmLabel = appString(R.string.set_delete_dialog_confirm),
            onDismiss = onDismissDialog,
            onConfirm = onConfirmDeleteAccount
        )
    }

    if (state.dialog == SettingsDialog.SIGN_OUT) {
        SettingsConfirmDialog(
            title = appString(R.string.set_sign_out_dialog_title),
            body = appString(R.string.set_sign_out_dialog_body),
            confirmLabel = appString(R.string.set_sign_out_dialog_confirm),
            onDismiss = onDismissDialog,
            onConfirm = onConfirmSignOut
        )
    }
}

@Composable
private fun ColumnScope.SettingsContent(
    privacy: PrivacyPreferences?,
    pending: Set<PrivacySetting>,
    isArabic: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
    onPrivacyChange: (PrivacySetting, Boolean) -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                bottom = AppSpacing.lg
            )
    ) {
        AppSectionLabel(
            text = appString(R.string.set_section_language),
            topPadding = 2.dp,
            bottomPadding = 8.dp
        )

        LanguageSegmentedControl(
            isArabic = isArabic,
            onSelect = onLanguageSelected
        )

        if (privacy != null) {
            AppSectionLabel(
                text = appString(R.string.set_section_privacy),
                topPadding = 16.dp,
                bottomPadding = 8.dp
            )

            PrivacyCard(
                privacy = privacy,
                pending = pending,
                onPrivacyChange = onPrivacyChange
            )
        }

        AppSectionLabel(
            text = appString(R.string.set_section_account),
            topPadding = 16.dp,
            bottomPadding = 8.dp
        )

        AccountCard(onOpenDialog = onOpenDialog)

        VersionFooter()
    }
}

/** `.seg`: صندوق بحد ١dp ونصف قطر ٩dp، الخلية النشطة بخلفية زرقاء ونص أبيض. */
@Composable
private fun LanguageSegmentedControl(
    isArabic: Boolean,
    onSelect: (AppLanguage) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(9.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = palette.line, shape = shape)
    ) {
        LanguageCell(
            label = appString(R.string.set_language_arabic),
            selected = isArabic,
            onClick = { onSelect(AppLanguage.ARABIC) },
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.line)
        )
        LanguageCell(
            label = appString(R.string.set_language_english),
            selected = !isArabic,
            onClick = { onSelect(AppLanguage.ENGLISH) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LanguageCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (selected) palette.primary else palette.card)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) palette.onInk else palette.inkTertiary
        )
    }
}

/** كارت مفاتيح الخصوصية الأربعة. */
@Composable
private fun PrivacyCard(
    privacy: PrivacyPreferences,
    pending: Set<PrivacySetting>,
    onPrivacyChange: (PrivacySetting, Boolean) -> Unit
) {
    val palette = LocalAppPalette.current
    val rows = listOf(
        Triple(
            PrivacySetting.LOCATION,
            appString(R.string.set_privacy_location),
            appString(R.string.set_privacy_location_sub)
        ),
        Triple(
            PrivacySetting.INTERESTS,
            appString(R.string.set_privacy_interests),
            appString(R.string.set_privacy_interests_sub)
        ),
        Triple(
            PrivacySetting.WORK_PREFERENCES,
            appString(R.string.set_privacy_work),
            appString(R.string.set_privacy_work_sub)
        ),
        Triple(
            PrivacySetting.PHOTO,
            appString(R.string.set_privacy_photo),
            appString(R.string.set_privacy_photo_sub)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = palette.card, shape = RoundedCornerShape(14.dp))
            .border(width = 1.dp, color = palette.line, shape = RoundedCornerShape(14.dp))
            .padding(horizontal = 13.dp)
    ) {
        rows.forEachIndexed { index, row ->
            val setting = row.first
            val hidden = privacy.isHidden(setting)
            val isPending = setting in pending

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = hidden,
                        enabled = !isPending,
                        role = Role.Switch,
                        onValueChange = { checked -> onPrivacyChange(setting, checked) }
                    )
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.second,
                        fontSize = 13.5.sp,
                        lineHeight = 18.9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink
                    )
                    Text(
                        text = row.third,
                        fontSize = 11.sp,
                        lineHeight = 16.5.sp,
                        color = palette.inkTertiary
                    )
                }
                SettingsToggle(on = hidden)
            }

            if (index != rows.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)
            }
        }
    }
}

/**
 * `.toggle`: ٣٨×٢٢dp، الخلفية `--ink` لما يكون مفتوح و`--paper-2` لما يكون مقفول،
 * والمقبض دايرة ١٦dp جوه.
 */
@Composable
private fun SettingsToggle(on: Boolean) {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .size(width = 38.dp, height = 22.dp)
            .clip(CircleShape)
            .background(if (on) palette.ink else palette.paperSecondary)
            .border(
                width = 1.dp,
                color = if (on) palette.ink else palette.line,
                shape = CircleShape
            ),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(palette.card)
        )
    }
}

/** كارت الحساب: طلب حذف الحساب، وتسجيل الخروج. */
@Composable
private fun AccountCard(onOpenDialog: (SettingsDialog) -> Unit) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = palette.card, shape = RoundedCornerShape(14.dp))
            .border(width = 1.dp, color = palette.line, shape = RoundedCornerShape(14.dp))
            .padding(horizontal = 13.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    onOpenDialog(SettingsDialog.DELETE_ACCOUNT)
                }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appString(R.string.set_delete_account),
                    fontSize = 13.5.sp,
                    lineHeight = 18.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = appString(R.string.set_delete_account_sub),
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkTertiary
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_left),
                contentDescription = null,
                tint = palette.inkQuaternary,
                modifier = Modifier.size(AppDimens.chevronSize)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onOpenDialog(SettingsDialog.SIGN_OUT) }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appString(R.string.set_sign_out),
                    fontSize = 13.5.sp,
                    lineHeight = 18.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error
                )
                Text(
                    text = appString(R.string.set_sign_out_sub),
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkTertiary
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_logout),
                contentDescription = null,
                tint = palette.inkQuaternary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** سطر الإصدار أسفل الشاشة: رقم النسخة والمعهد بخط أحادي. */
@Composable
private fun VersionFooter() {
    val palette = LocalAppPalette.current
    val style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = AppFontFamily.mono,
        fontSize = 9.sp,
        letterSpacing = 0.1.em
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = appString(R.string.set_version),
            style = style,
            color = palette.inkQuaternary
        )
        Text(
            text = appString(R.string.set_institute_short),
            style = style,
            color = palette.inkQuaternary
        )
    }
}

/** حوار تأكيد للأفعال اللي مش سهلة الرجوع (حذف الحساب وتسجيل الخروج). */
@Composable
private fun SettingsConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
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
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
        },
        text = {
            Text(
                text = body,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = palette.inkSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error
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
