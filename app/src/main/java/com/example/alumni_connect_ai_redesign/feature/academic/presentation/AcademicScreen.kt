package com.example.alumni_connect_ai_redesign.feature.academic.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack
import java.util.Locale
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState

/**
 * شاشة ٣٤ — المعلومات الأكاديمية.
 *
 * للقراءة فقط: لافتة "بيانات تجريبية SYNTHETIC"، كارت بصفوف القسم والتخصص
 * والمسار والمستوى، وكارت داكن فيه المعدل التراكمي كرقم مقياس.
 */
@Composable
fun AcademicScreenRoute(
    viewModel: AcademicViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AcademicScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry
    )
}

@Composable
fun AcademicScreen(
    state: AcademicUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val record = state.record

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.acad_title),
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

            error is AppError.NotFound -> AppEmptyState(
                icon = R.drawable.ic_book,
                title = appString(R.string.acad_empty_title),
                body = appString(R.string.acad_empty_body),
                modifier = Modifier.weight(1f)
            )

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            record != null -> AcademicContent(record = record)

            else -> Box(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColumnScope.AcademicContent(record: AcademicRecord) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                top = AppSpacing.sm,
                bottom = AppSpacing.lg
            )
    ) {
        SyntheticBanner()

        AcademicRowsCard(record = record)

        Spacer(modifier = Modifier.height(AppSpacing.mdPlus))

        AcademicGpaCard(record = record)
    }
}

/**
 * لافتة `.banner.quiet` مع كلمة `SYNTHETIC` بخط أحادي المسافة زي التصميم.
 *
 * بنيناها هنا بدل [com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner]
 * لأن الكلمة جوه الجملة ليها نمط مختلف، و`AppBanner` بياخد نص عادي.
 */
@Composable
private fun SyntheticBanner() {
    val palette = LocalAppPalette.current
    val banner = appString(R.string.acad_banner)
    val tag = SYNTHETIC_TAG
    val text: AnnotatedString = buildAnnotatedString {
        val start = banner.indexOf(tag)
        if (start < 0) {
            append(banner)
            return@buildAnnotatedString
        }
        append(banner.substring(0, start))
        withStyle(
            SpanStyle(fontFamily = AppFontFamily.mono, fontSize = 9.sp, letterSpacing = 0.02.em)
        ) {
            append(tag)
        }
        append(banner.substring(start + tag.length))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = AppTokens.BlueBg, shape = RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                color = palette.line,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = palette.inkTertiary,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(15.dp)
        )
        Text(
            text = text,
            fontSize = 11.5.sp,
            lineHeight = 18.4.sp,
            color = palette.inkSecondary
        )
    }
}

/** كارت الصفوف: القسم، التخصص، المسار، المستوى — بدون حشو رأسي عشان الصفوف تفضل زي التصميم. */
@Composable
private fun AcademicRowsCard(record: AcademicRecord) {
    val palette = LocalAppPalette.current
    val rows = listOf(
        appString(R.string.acad_label_department) to record.department,
        appString(R.string.acad_label_major) to record.major,
        appString(R.string.acad_label_track) to (record.trackName ?: record.track.label()),
        appString(R.string.acad_label_level) to (
            record.levelNumber?.let { appString(R.string.acad_level_number, it) }
                ?: record.level.label()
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = row.first,
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkTertiary
                )
                Text(
                    text = row.second,
                    fontSize = 13.5.sp,
                    lineHeight = 18.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)
            }
        }
    }
}

/** كارت المعدل التراكمي الداكن — الرقم بخط أحادي واتجاه LTR زي `.metric`. */
@Composable
private fun AcademicGpaCard(record: AcademicRecord) {
    val palette = LocalAppPalette.current
    val gpaText = String.format(Locale.US, "%.1f", record.gpa)
    val scaleText = String.format(Locale.US, "%.1f", record.gpaScale)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = palette.ink, shape = RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = appString(R.string.acad_gpa),
                fontSize = 11.5.sp,
                color = AppTokens.OnInk62
            )
            Text(
                text = appString(R.string.acad_gpa_tag),
                fontFamily = AppFontFamily.mono,
                fontSize = 9.5.sp,
                letterSpacing = 0.14.em,
                color = AppTokens.OnInk50
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = gpaText,
                    fontFamily = AppFontFamily.mono,
                    fontSize = 36.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.03).em,
                    color = palette.onInkMuted
                )
                Text(
                    text = appString(R.string.acad_gpa_scale, scaleText),
                    fontSize = 11.sp,
                    color = AppTokens.OnInk50,
                    modifier = Modifier
                        .padding(start = 7.dp)
                        .padding(bottom = 3.dp)
                )
            }
        }
    }
}

/** اسم الكلمة اللي بنميّزها بخط أحادي جوه اللافتة. */
private const val SYNTHETIC_TAG = "SYNTHETIC"

@Composable
private fun AcademicTrack.label(): String = appString(
    when (this) {
        AcademicTrack.SCIENTIFIC -> R.string.acad_track_scientific
        AcademicTrack.LITERARY -> R.string.acad_track_literary
    }
)

@Composable
private fun AcademicLevel.label(): String = appString(
    when (this) {
        AcademicLevel.FIRST -> R.string.acad_level_first
        AcademicLevel.SECOND -> R.string.acad_level_second
        AcademicLevel.THIRD -> R.string.acad_level_third
        AcademicLevel.FOURTH -> R.string.acad_level_fourth
    }
)
