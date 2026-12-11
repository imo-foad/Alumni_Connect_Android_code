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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.theme.AlumniConnectTheme

/** اسم الحقل التقني زي ما التصميم بيكتبه. */
private const val RetryFieldName = "retry_after_seconds"

/**
 * توصيل شاشة ٠٥ بالـ ViewModel.
 *
 * الانتقال لشاشة ٠٦ بيحصل مرة واحدة لما الفحص يرجع "مؤكَّد"
 * ([VerifyUiState.navigateToConfirmed]).
 */
@Composable
fun VerifyScreenRoute(
    viewModel: VerifyViewModel,
    onBack: () -> Unit,
    onVerified: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.navigateToConfirmed) {
        if (state.navigateToConfirmed) onVerified()
    }

    VerifyScreen(
        state = state,
        onCheckStatus = viewModel::checkStatus,
        onResend = viewModel::resend,
        onBack = onBack,
        modifier = modifier
    )
}

/**
 * شاشة ٠٥ — بانتظار فتح رابط التأكيد.
 *
 * المقاسات من مستند التصميم (١px = ١dp): الشريط ٥٤، مربّع الظرف ٥٢×٥٢ بحواف ١٥،
 * العنوان ٢٣/٧٠٠، الوصف ١٢.٥، كارت الحالة حشو ١١×١٢ وحد متقطّع، صفوف الخطوات
 * حشو ١٢، والزر ٤٦.
 */
@Composable
fun VerifyScreen(
    state: VerifyUiState,
    onCheckStatus: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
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
            onAction = onBack,
            actionIcon = R.drawable.ic_chevron_right,
            actionDescription = appString(R.string.action_back)
        )
        HorizontalDivider(thickness = 1.dp, color = VerifyRowDividerColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VerifyGutter)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(VerifyBlueBackground)
                        .border(1.dp, VerifyBadgeBorder, RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_mail),
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = appString(R.string.verify_pending_heading),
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
                text = pendingLede(state.maskedEmail),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 21.sp
                ),
                color = palette.inkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            VerifyStatusCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(VerifyBlueBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_clock),
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(11.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.verify_status_pending_title),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.ink
                        )
                        Text(
                            text = appString(R.string.verify_status_pending_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.inkTertiary
                        )
                    }

                    Spacer(modifier = Modifier.width(11.dp))

                    VerifyStatusPill(
                        text = appString(R.string.verify_status_pending_pill),
                        tone = VerifyPillTone.WARN
                    )
                }
            }

            VerifySectionLabel(text = appString(R.string.verify_steps_label))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VerifyCardRadius))
                    .border(1.dp, palette.line, RoundedCornerShape(VerifyCardRadius))
                    .padding(horizontal = 13.dp)
            ) {
                VerifyStepRow(
                    index = "01",
                    title = appString(R.string.verify_step1_title),
                    subtitle = appString(R.string.verify_step1_subtitle),
                    icon = R.drawable.ic_mail
                )
                VerifyRowDivider()
                VerifyStepRow(
                    index = "02",
                    title = appString(R.string.verify_step2_title),
                    subtitle = appString(R.string.verify_step2_subtitle),
                    icon = R.drawable.ic_arrow
                )
                VerifyRowDivider()
                VerifyStepRow(
                    index = "03",
                    title = appString(R.string.verify_step3_title),
                    subtitle = appString(R.string.verify_step3_subtitle),
                    icon = R.drawable.ic_arrow,
                    flipIcon = true
                )
            }

            Spacer(modifier = Modifier.height(VerifyButtonTopGap))

            AppButton(
                text = appString(R.string.verify_check_action),
                onClick = onCheckStatus,
                variant = AppButtonVariant.Primary,
                fillMaxWidth = true,
                enabled = !state.isChecking,
                leadingIcon = {
                    if (state.isChecking) {
                        AppLoadingIndicator(size = 16.dp, color = palette.card)
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = null,
                            tint = palette.card,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            VerifySplitRow(
                start = {
                    Text(
                        text = appString(R.string.verify_resend_question),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = palette.inkTertiary
                    )
                },
                end = {
                    Text(
                        text = retryLine(state.resendSecondsLeft),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.inkQuaternary
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            VerifyResendButton(
                text = if (state.canResend) {
                    appString(R.string.verify_resend_action)
                } else {
                    appString(R.string.verify_resend_disabled)
                },
                enabled = state.canResend,
                onClick = onResend
            )

            val message = state.message
            if (message != null) {
                VerifyMessageText(
                    text = messageText(message),
                    isError = message is VerifyMessage.Failure
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            VerifyQuietBanner(text = noteText())

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** "طلبنا إرسال رابط تأكيد إلى …" — البريد بخط ثابت زي التصميم. */
@Composable
private fun pendingLede(maskedEmail: String): AnnotatedString {
    // النصوص بتتقرأ بره buildAnnotatedString لأن الـ lambda بتاعتها مش
    // @Composable، فمينفعش تنادي appString جوّاها.
    val prefix = appString(R.string.verify_pending_lede_prefix)
    val suffix = appString(R.string.verify_pending_lede_suffix)
    return buildAnnotatedString {
        append(prefix)
        append(" ")
        withStyle(
            SpanStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
        ) {
            append(maskedEmail)
        }
        append(suffix)
    }
}

/**
 * سطر المهلة: النص الثابت وبعده قيمة بخط ثابت.
 *
 * التصميم بيكتب اسم الحقل `retry_after_seconds` لأنه ورقة مواصفات؛ في التطبيق
 * بنعرض نفس المكان بعدد الثواني الحقيقي المتبقي، والاسم بيرجع يظهر لما مفيش
 * عدّاد شغال.
 */
@Composable
private fun retryLine(secondsLeft: Int): AnnotatedString {
    val label = appString(R.string.verify_retry_label)
    val value = if (secondsLeft > 0) secondsLeft.toString() else RetryFieldName
    return buildAnnotatedString {
        append(label)
        append(" ")
        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 9.sp)) {
            append(value)
        }
    }
}

/** نص اللافتة الهادئة تحت زر إعادة الإرسال، مع اسم الحقل بخط ثابت. */
@Composable
private fun noteText(): AnnotatedString {
    val full = appString(R.string.verify_note)
    val parts = full.split(RetryFieldName)
    if (parts.size != 2) return buildAnnotatedString { append(full) }
    return buildAnnotatedString {
        append(parts[0])
        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 9.sp)) {
            append(RetryFieldName)
        }
        append(parts[1])
    }
}

/** نص رسالة الحالة تحت زر إعادة الإرسال. */
@Composable
private fun messageText(message: VerifyMessage): String = when (message) {
    VerifyMessage.StillPending -> appString(R.string.verify_msg_still_pending)
    VerifyMessage.Resent -> appString(R.string.verify_msg_resent)
    VerifyMessage.AttemptsExhausted -> appString(R.string.verify_msg_exhausted)
    VerifyMessage.WrongPassword -> appString(R.string.verify_msg_wrong_password)
    is VerifyMessage.Failure -> appString(message.error.messageRes())
}

/**
 * لافتة المعلومات الهادئة (`.banner.quiet`): خلفية زرقاء فاتحة وحد `--line`،
 * أيقونة درع ١٥dp ونص ١١.٥dp بلون `--ink-2`.
 */
@Composable
internal fun VerifyQuietBanner(text: AnnotatedString) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VerifyBlueBackground)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_shield),
            contentDescription = null,
            tint = VerifyQuietBannerText,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 18.sp
            ),
            color = VerifyQuietBannerText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(name = "Verify - pending", showBackground = true, locale = "ar", widthDp = 375, heightDp = 812)
@Composable
private fun VerifyScreenPreview() {
    AlumniConnectTheme {
        VerifyScreen(
            state = VerifyUiState(
                email = "sara@example.com",
                maskedEmail = "s••••@example.com",
                resendSecondsLeft = 42
            ),
            onCheckStatus = {},
            onResend = {},
            onBack = {}
        )
    }
}
