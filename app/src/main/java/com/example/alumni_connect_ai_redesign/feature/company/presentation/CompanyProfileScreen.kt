package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimeline
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTimelineEntry
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CompanyProfile
import com.example.alumni_connect_ai_redesign.domain.model.VerificationEventKind

/** ملف الشركة (٤٢): قراءة فقط، من غير زر طلب توثيق (التصميم ما بيرسمهوش). */
@Composable
fun CompanyProfileScreenRoute(
    viewModel: CompanyProfileViewModel,
    onBack: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    CompanyProfileScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenTab = onOpenTab,
        onOpenWebsite = { url -> runCatching { uriHandler.openUri(url) } }
    )
}

@Composable
fun CompanyProfileScreen(
    state: CompanyProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onOpenWebsite: (String) -> Unit
) {
    CompanyScreenFrame(
        title = appString(R.string.co_profile_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        activeTab = CompanyTab.PROFILE,
        onSelectTab = onOpenTab
    ) {
        val profile = state.profile ?: return@CompanyScreenFrame
        ProfileContent(profile, onOpenWebsite)
    }
}

@Composable
private fun ProfileContent(profile: CompanyProfile, onOpenWebsite: (String) -> Unit) {
    val palette = LocalAppPalette.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        AppAvatar(initial = profile.initial, size = 48.dp, shape = AppAvatarShape.SQUARE)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = profile.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
            Text(
                text = appString(R.string.co_profile_line, profile.sector, profile.city, profile.role.label()),
                fontSize = 11.5.sp,
                color = palette.inkTertiary
            )
        }
    }

    // الإطار ٤٢ بيعرض الحالات الأربع كمرجع ثابت: VERIFIED نجاح، REJECTED خطأ، والباقي محايد.
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        AppStatusPill(text = "VERIFIED", tone = AppPillTone.OK)
        AppStatusPill(text = "PENDING", tone = AppPillTone.NEUTRAL)
        AppStatusPill(text = "REJECTED", tone = AppPillTone.BAD)
        AppStatusPill(text = "SUSPENDED", tone = AppPillTone.NEUTRAL)
    }

    AppSectionLabel(text = appString(R.string.co_history), topPadding = 6.dp)
    CompanyCard {
        AppTimeline(
            entries = profile.history.mapIndexed { index, event ->
                val (title, note) = when (event.kind) {
                    VerificationEventKind.VERIFIED -> R.string.co_ev_verified to R.string.co_ev_verified_note
                    VerificationEventKind.CREATED -> R.string.co_ev_created to R.string.co_ev_created_note
                    VerificationEventKind.REJECTED -> R.string.co_ev_rejected to R.string.co_ev_rejected_note
                    VerificationEventKind.SUSPENDED -> R.string.co_ev_suspended to R.string.co_ev_suspended_note
                }
                AppTimelineEntry(
                    title = appString(title),
                    stamp = ArabicDates.deadlineFull(event.atEpochMillis),
                    highlighted = index == 0,
                    body = appString(note)
                )
            },
            modifier = Modifier.padding(vertical = 10.dp)
        )
    }

    CompanyHint(text = appString(R.string.co_profile_hint))

    CompanyCard {
        val website = profile.website
        if (website != null) {
            AppListRow(
                title = website,
                subtitle = appString(R.string.co_label_website),
                onClick = { onOpenWebsite(website) },
                trailing = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow),
                        contentDescription = null,
                        tint = palette.inkQuaternary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
        AppListRow(
            title = appString(R.string.co_location_fmt, profile.city),
            subtitle = appString(R.string.co_label_location),
            showDivider = false
        )
    }
}
