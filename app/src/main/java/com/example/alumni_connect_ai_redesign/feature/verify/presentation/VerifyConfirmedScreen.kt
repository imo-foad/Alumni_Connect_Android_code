package com.example.alumni_connect_ai_redesign.feature.verify.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme

/** الكلمات التقنية اللي التصميم بيكتبها بخط ثابت داخل الملاحظة. */
private val TechnicalTokens = listOf("finalize-registration", "account_status = ACTIVE")

/** توصيل شاشة ٠٦ بالـ ViewModel. */
@Composable
fun VerifyConfirmedScreenRoute(
    viewModel: VerifiedViewModel,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    VerifyConfirmedScreen(
        state = state,
        onClose = onClose,
        onContinue = onContinue,
        modifier = modifier
    )
}

/**
 * شاشة ٠٦ — تم تأكيد البريد.
 *
 * المقاسات من مستند التصميم: دايرة الصح ٨٢×٨٢، العنوان ٢٣/٧٠٠، كارت الحالة
 * حشو ١٤ وحد متقطّع، صفوف "بعد ذلك" بمربّع أيقونة ٣٢dp، والزر ٤٦.
 */
@Composable
fun VerifyConfirmedScreen(
    state: VerifiedUiState,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
            .statusBarsPadding()
            .screenBottomInset()
            .verticalScroll(rememberScrollState())
    ) {
        VerifyTopBar(
            title = appString(R.string.verify_title),
            onAction = onClose,
            actionIcon = R.drawable.ic_close,
            actionDescription = appString(R.string.verify_close)
        )
        HorizontalDivider(thickness = 1.dp, color = VerifyRowDividerColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VerifyGutter)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(VerifyCheckBackground)
                        .border(1.dp, VerifyCheckBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = null,
                        tint = VerifySage,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = appString(R.string.verify_confirmed_heading),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 31.sp
                ),
                color = palette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = appString(R.string.verify_confirmed_lede),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 21.sp
                ),
                color = palette.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            VerifyStatusCard(horizontalPadding = 14.dp, verticalPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_mail),
                        contentDescription = null,
                        tint = palette.inkTertiary,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(modifier = Modifier.width(11.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.maskedEmail,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.ink
                        )
                        Text(
                            text = confirmedLine(state.confirmedDate),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.inkTertiary
                        )
                    }

                    Spacer(modifier = Modifier.width(11.dp))

                    VerifyStatusPill(
                        text = appString(R.string.verify_confirmed_pill),
                        tone = VerifyPillTone.OK
                    )
                }
            }

            VerifySectionLabel(text = appString(R.string.verify_after_label))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VerifyCardRadius))
                    .border(1.dp, palette.line, RoundedCornerShape(VerifyCardRadius))
                    .padding(horizontal = 13.dp)
            ) {
                VerifyInfoRow(
                    icon = R.drawable.ic_badge,
                    title = appString(R.string.verify_identity_title),
                    subtitle = appString(R.string.verify_identity_subtitle)
                )
                VerifyRowDivider()
                VerifyInfoRow(
                    icon = R.drawable.ic_user,
                    title = appString(R.string.verify_profile_title),
                    subtitle = appString(R.string.verify_profile_subtitle),
                    showChevron = true
                )
            }

            Spacer(modifier = Modifier.height(VerifyButtonTopGap))

            AppButton(
                text = appString(R.string.verify_continue_action),
                onClick = onContinue,
                variant = AppButtonVariant.Primary,
                fillMaxWidth = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = technicalNote(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 17.sp
                ),
                color = palette.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * سطر "بريد مؤكّد · ٣٠ نوفمبر ٢٠٢٦".
 *
 * التاريخ بيتنسّق في الـ ViewModel من وقت التأكيد اللي رجع من المستودع،
 * فلو لسه بيحمّل بيعرض الجزء الثابت بس.
 */
@Composable
private fun confirmedLine(date: String?): String {
    val label = appString(R.string.verify_confirmed_line)
    return if (date.isNullOrBlank()) label else label + " " + date
}

/** صف في كارت "بعد ذلك": مربّع أيقونة ٣٢dp، عنوان ووصف، وسهم اختياري. */
@Composable
private fun VerifyInfoRow(
    icon: Int,
    title: String,
    subtitle: String,
    showChevron: Boolean = false
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VerifyTileIcon(icon = icon)
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = palette.inkTertiary
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(11.dp))
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_left),
                contentDescription = null,
                tint = palette.inkQuaternary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/** الملاحظة التقنية تحت الزر، بأسماء الحقول بخط ثابت زي التصميم. */
@Composable
private fun technicalNote(): AnnotatedString {
    val full = appString(R.string.verify_technical_note)
    return buildAnnotatedString {
        var rest = full
        while (rest.isNotEmpty()) {
            val token = TechnicalTokens.firstOrNull { rest.startsWith(it) }
            if (token != null) {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 9.sp)) {
                    append(token)
                }
                rest = rest.substring(token.length)
            } else {
                append(rest.first())
                rest = rest.drop(1)
            }
        }
    }
}

@Preview(name = "Verify - confirmed", showBackground = true, locale = "ar", widthDp = 375, heightDp = 812)
@Composable
private fun VerifyConfirmedScreenPreview() {
    AlumniConnectTheme {
        VerifyConfirmedScreen(
            state = VerifiedUiState(
                maskedEmail = "s••••@example.com",
                confirmedDate = "٣٠ نوفمبر ٢٠٢٦",
                isLoading = false
            ),
            onClose = {},
            onContinue = {}
        )
    }
}
