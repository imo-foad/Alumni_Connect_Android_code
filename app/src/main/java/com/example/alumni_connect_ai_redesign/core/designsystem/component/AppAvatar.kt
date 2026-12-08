package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/** شكل الصورة الرمزية: دايرة (`.ava`) أو مربّع بحواف ١١dp (`.ava.sq`). */
enum class AppAvatarShape { CIRCLE, SQUARE }

/**
 * الصورة الرمزية بالحرف الأول — `.ava` في المستند.
 *
 * المقاس الافتراضي ٤٠dp، والحرف ١٢.٥dp بوزن ٦٠٠ بلون `--ink-2` على خلفية
 * `--paper-2`. [background] بيسمح للشاشة تدّي لون أفتح (زي صورة البرنامج).
 */
@Composable
fun AppAvatar(
    initial: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: AppAvatarShape = AppAvatarShape.CIRCLE,
    background: Color? = null,
    contentColor: Color? = null
) {
    val palette = LocalAppPalette.current
    val clipShape = if (shape == AppAvatarShape.SQUARE) {
        RoundedCornerShape(11.dp)
    } else {
        CircleShape
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(clipShape)
            .background(background ?: AppTokens.Paper2),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = contentColor ?: palette.inkSecondary
        )
    }
}
