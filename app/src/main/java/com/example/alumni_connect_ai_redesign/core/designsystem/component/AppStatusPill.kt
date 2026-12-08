package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * نغمات شارة الحالة — نفس `.st` و`.st.ok/.warn/.bad/.info/.ink` في المستند.
 *
 * [ON_DARK] هي شارة الكارت الغامق (حد شفاف ونص فاتح ونقطة برتقالية فاتحة).
 */
enum class AppPillTone { NEUTRAL, OK, WARN, BAD, INFO, INK, ON_DARK }

/**
 * شارة حالة (`.st`): نص ١٠.٥dp بوزن ٦٠٠، حشو ٢×٦dp، حواف ٤dp، ونقطة ٦dp
 * اختيارية قبله.
 */
@Composable
fun AppStatusPill(
    text: String,
    tone: AppPillTone = AppPillTone.NEUTRAL,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    val palette = LocalAppPalette.current

    val textColor = when (tone) {
        AppPillTone.NEUTRAL -> palette.inkSecondary
        AppPillTone.OK -> AppTokens.Sage
        AppPillTone.WARN -> AppTokens.BrassText
        AppPillTone.BAD -> AppTokens.Clay
        AppPillTone.INFO -> palette.primary
        AppPillTone.INK -> AppTokens.InkOnDark
        AppPillTone.ON_DARK -> Color(0xFFF5F1E6)
    }
    val borderColor = when (tone) {
        AppPillTone.NEUTRAL -> palette.line
        AppPillTone.OK -> AppTokens.SageBorder
        AppPillTone.WARN -> AppTokens.BrassBorder
        AppPillTone.BAD -> AppTokens.ClayBorder
        AppPillTone.INFO -> AppTokens.BlueBorder
        AppPillTone.INK -> palette.ink
        AppPillTone.ON_DARK -> AppTokens.OnInk28
    }
    val backgroundColor = when (tone) {
        AppPillTone.NEUTRAL -> palette.card
        AppPillTone.OK -> AppTokens.SageBg
        AppPillTone.WARN -> AppTokens.BrassBg
        AppPillTone.BAD -> AppTokens.ClayBg
        AppPillTone.INFO -> AppTokens.BlueBg
        AppPillTone.INK -> palette.ink
        AppPillTone.ON_DARK -> Color.Transparent
    }
    val dotColor = when (tone) {
        AppPillTone.NEUTRAL -> palette.inkQuaternary
        AppPillTone.OK -> AppTokens.Sage
        AppPillTone.WARN -> AppTokens.Brass
        AppPillTone.BAD -> AppTokens.Clay
        AppPillTone.INFO -> AppTokens.Sky
        AppPillTone.INK -> AppTokens.InkOnDark
        AppPillTone.ON_DARK -> AppTokens.BrassLight
    }

    val shape = RoundedCornerShape(4.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = textColor
        )
    }
}
