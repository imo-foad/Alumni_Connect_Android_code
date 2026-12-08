package com.example.alumni_connect_ai_redesign.feature.identities.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.identityKindLabel
import com.example.alumni_connect_ai_redesign.core.localization.identityNoteLabel
import com.example.alumni_connect_ai_redesign.core.localization.identityPermissionLabel
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind

/** الهامش الجانبي في `.bd` — ٢٠dp. */
private val IdentitiesGutter = 20.dp

/** نصف قطر الكروت `--r3` — ١٤dp. */
private val IdentitiesCardRadius = 14.dp

/** مسار شاشة الهويات — الحالة من الـ ViewModel والتنقّل من برّه. */
@Composable
fun IdentitiesScreenRoute(
    viewModel: IdentitiesViewModel,
    onBack: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenRoleDashboard: (IdentityKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // تفعيل هوية طالب أو هيئة تدريس بيفتح لوحتها (٣٧/٣٨) — حدث لمرة واحدة
    // من القناة، مش إشارة متخزنة في الحالة.
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is IdentitiesEvent.OpenDashboard -> onOpenRoleDashboard(event.kind)
            }
        }
    }

    IdentitiesScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onActivate = viewModel::activate,
        onSelectTab = onSelectTab,
        modifier = modifier
    )
}

/**
 * شاشة الهويات: الهويات الموثّقة المرتبطة بالحساب وحالة كل هوية وصلاحياتها.
 *
 * الإطار ٠٨ = هويتان (واحدة نشطة)، الإطار ٠٩ = لا توجد هويات.
 */
@Composable
fun IdentitiesScreen(
    state: IdentitiesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onActivate: (String) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val switchError = state.switchError

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
        ) {
            AppTopBar(
                title = appString(R.string.identities_title),
                onBack = onBack,
                backDescription = appString(R.string.action_back)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = IdentitiesGutter)
            ) {
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = appString(R.string.identities_lede),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 21.25.sp
                    ),
                    color = palette.inkTertiary
                )

                when {
                    state.isLoading -> IdentitiesLoading()

                    error != null -> IdentitiesError(
                        text = appString(error.messageRes()),
                        onRetry = onRetry
                    )

                    state.isEmpty -> AppEmptyState(
                        icon = R.drawable.ic_id,
                        title = appString(R.string.identities_empty_title),
                        body = appString(R.string.identities_empty_body)
                    )

                    else -> {
                        state.identities.forEachIndexed { index, identity ->
                            Spacer(modifier = Modifier.height(if (index == 0) 14.dp else 10.dp))
                            IdentityCard(
                                identity = identity,
                                onActivate = { onActivate(identity.id) }
                            )
                        }

                        if (switchError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AppBanner(
                                text = appString(switchError.messageRes()),
                                icon = R.drawable.ic_alert,
                                tone = AppBannerTone.BAD
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        AppBanner(
                            text = appString(R.string.identities_note),
                            icon = R.drawable.ic_shield
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        AppTabBar(active = AppTab.PROFILE, onTabSelected = onSelectTab)
    }
}

/**
 * كارت هوية: صورة ونوعها وتاريخ التوثيق وشارة الحالة، ثم فاصل، ثم الصلاحيات
 * كشرائح. الهوية النشطة بحد غامق وخلفية بيضاء، وغير النشطة بخلفية `--paper`.
 */
@Composable
private fun IdentityCard(
    identity: Identity,
    onActivate: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(IdentitiesCardRadius)
    val active = identity.isActive
    val avatarBackground = identity.avatarTint?.let { Color(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) palette.card else palette.paper)
            .border(1.dp, if (active) palette.ink else palette.line, shape)
            .then(
                if (active) {
                    Modifier
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onActivate)
                }
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppAvatar(
                initial = identity.avatarInitial,
                shape = AppAvatarShape.SQUARE,
                background = avatarBackground
            )
            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = identityKindLabel(identity.kind) + " · " + identity.program,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (active) palette.ink else palette.inkSecondary
                )
                Text(
                    text = if (active) {
                        appString(R.string.identities_verified_prefix) +
                            ArabicDates.latinDate(identity.verifiedAtEpochMillis)
                    } else {
                        appString(R.string.identities_inactive_subtitle)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.inkTertiary
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (active) {
                AppStatusPill(
                    text = appString(R.string.identities_current),
                    tone = AppPillTone.INK,
                    showDot = false
                )
            } else {
                AppStatusPill(text = appString(R.string.identities_inactive))
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = AppTokens.Line2,
            modifier = Modifier.padding(vertical = 10.dp)
        )

        Text(
            text = appString(R.string.identities_permissions),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.inkSecondary,
            modifier = Modifier.padding(bottom = 7.dp)
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            identity.permissions.forEach { permission ->
                AppChip(
                    text = identityPermissionLabel(permission),
                    active = active,
                    showCheck = active
                )
            }
            identity.note?.let { note ->
                AppChip(text = identityNoteLabel(note), dashed = true)
            }
        }
    }
}

/** حالة التحميل. */
@Composable
private fun IdentitiesLoading() {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = palette.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}

/** حالة الخطأ مع إعادة المحاولة. */
@Composable
private fun IdentitiesError(text: String, onRetry: () -> Unit) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = palette.inkSecondary
        )
        TextButton(onClick = onRetry) {
            Text(
                text = appString(R.string.home_retry),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primary
            )
        }
    }
}
