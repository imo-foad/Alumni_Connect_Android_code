package com.example.alumni_connect_ai_redesign.feature.program.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Program
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/**
 * شاشتا ١٥ و١٦ — تفاصيل البرنامج.
 *
 * نفس الشاشة في حالتين بس: مسجّل ومقعدك محجوز، أو قائمة انتظار. الاختلاف كله
 * في الشارة واللافتة ونص المقاعد ونص الزرار، مش في التخطيط.
 */
@Composable
fun ProgramDetailScreenRoute(
    viewModel: ProgramDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ProgramDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry
    )
}

@Composable
fun ProgramDetailScreen(
    state: ProgramDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val detail = state.detail

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.program_title),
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

            detail != null -> ProgramDetailContent(detail = detail)

            else -> Box(modifier = Modifier.weight(1f))
        }
    }
}

/**
 * المحتوى + شريط الإجراءات السفلي (الزرار معطّل زي المستند).
 *
 * الدالة امتداد لـ [ColumnScope] عشان `Modifier.weight` شغال جواها — نفس
 * القاعدة اللي بتطبّق على أي شاشة بتستخدم weight/align جوه دالة مساعدة.
 */
@Composable
private fun ColumnScope.ProgramDetailContent(detail: ProgramDetail) {
    val program = detail.program
    val status = detail.status

    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
        ) {
            ProgramHeader(program = program)

            Text(
                text = program.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 31.sp,
                    letterSpacing = (-0.01).sp
                ),
                color = LocalAppPalette.current.ink,
                modifier = Modifier.padding(top = 14.dp)
            )

            Box(modifier = Modifier.padding(top = 10.dp)) {
                AppStatusPill(
                    text = appString(status.pillRes()),
                    tone = status.pillTone()
                )
            }

            AppBanner(
                text = appString(status.bannerRes()),
                icon = status.bannerIcon(),
                modifier = Modifier.padding(top = 14.dp)
            )

            ProgramInfoCard(program = program, status = status)

            AppSectionLabel(text = appString(R.string.program_skills_label))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                program.skills.forEach { skill ->
                    AppChip(text = skill)
                }
            }
        }

        AppActionBar(modifier = Modifier.screenBottomInset()) {
            AppButton(
                text = appString(status.actionRes()),
                onClick = {},
                enabled = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** صف الجهة: صورة مربّعة ٤٢dp بحرف البرنامج، واسم الجهة ونوعها. */
@Composable
private fun ProgramHeader(program: Program) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        AppAvatar(
            initial = program.organizationInitial,
            size = 42.dp,
            shape = AppAvatarShape.SQUARE,
            background = AppTokens.AvatarProgram
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = program.organizationName,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
            Text(
                text = program.organizationShortName + " · " +
                    appString(program.kind.labelRes()),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                color = palette.inkTertiary
            )
        }
    }
}

/** كارت البيانات: الموعد / المكان / المقاعد الأهلية. */
@Composable
private fun ProgramInfoCard(program: Program, status: RegistrationStatus) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(12.dp)

    // الشارة الخضراء "مؤكد" بتظهر مع التسجيل المؤكد بس (الإطار ١٥).
    val seatsTrailing: (@Composable () -> Unit)? =
        if (status == RegistrationStatus.REGISTERED && program.seatsConfirmed) {
            {
                AppStatusPill(
                    text = appString(R.string.program_seats_confirmed),
                    tone = AppPillTone.OK
                )
            }
        } else {
            null
        }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 14.dp)
    ) {
        ProgramInfoRow(
            icon = R.drawable.ic_cal,
            label = appString(R.string.program_date_label),
            value = ArabicDates.deadlineFullPadded(program.date.epochMillis),
            mono = true
        )

        ProgramInfoRow(
            icon = R.drawable.ic_pin,
            label = appString(R.string.program_place_label),
            value = program.place
        )

        ProgramInfoRow(
            icon = R.drawable.ic_users,
            label = appString(R.string.program_seats_label),
            value = program.seatsNote,
            showDivider = false,
            trailing = seatsTrailing
        )
    }
}

/**
 * صف داخل الكارت (`.lrow`): أيقونة ١٧dp بلون `--ink-4`، عنوان صغير فوق قيمة.
 *
 * الترتيب في المستند: العنوان (`.s`) فوق القيمة (`.t`) — مش العكس.
 */
@Composable
private fun ProgramInfoRow(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalAppPalette.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = palette.inkQuaternary,
                modifier = Modifier.size(17.dp)
            )

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = palette.inkTertiary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (mono) 12.sp else 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = if (mono) 16.8.sp else 18.9.sp,
                        fontFamily = if (mono) AppFontFamily.mono else AppFontFamily.sans
                    ),
                    color = palette.ink,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }

            val rowTrailing = trailing
            if (rowTrailing != null) {
                Spacer(modifier = Modifier.width(11.dp))
                rowTrailing()
            }
        }

        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = AppTokens.Line2)
        }
    }
}
