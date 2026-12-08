package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/** حالة خطوة في شريط الخطوات (`.steps` في مستند التصميم). */
enum class AppStepState { DONE, CURRENT, PENDING }

/** خطوة واحدة: نص + حالة. */
data class AppStep(val label: String, val state: AppStepState = AppStepState.PENDING)

/**
 * شريط الخطوات (`.steps`): دايرة ١٧dp برقم، ونص ١٠.٥dp بوزن ٦٠٠، وخط فاصل
 * ١dp بين الخطوات. الخطوة الحالية دايرتها زرقاء ونصها `--ink`، والمكتملة
 * دايرتها خضراء، والجاية بحد `--line`.
 */
@Composable
fun AppSteps(
    steps: List<AppStep>,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, step ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StepBadge(number = index + 1, state = step.state)

                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (step.state == AppStepState.CURRENT) palette.ink else palette.inkQuaternary
                )
            }

            if (index != steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 7.dp)
                        .height(1.dp)
                        .background(palette.line)
                )
            }
        }
    }
}

@Composable
private fun StepBadge(number: Int, state: AppStepState) {
    val palette = LocalAppPalette.current

    val background = when (state) {
        AppStepState.DONE -> palette.success
        AppStepState.CURRENT -> palette.primary
        AppStepState.PENDING -> Color.Transparent
    }
    val borderColor = when (state) {
        AppStepState.DONE -> palette.success
        AppStepState.CURRENT -> palette.primary
        AppStepState.PENDING -> palette.line
    }

    Box(
        modifier = Modifier
            .size(17.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontFamily = AppFontFamily.mono
            ),
            color = if (state == AppStepState.PENDING) palette.inkQuaternary else Color.White
        )
    }
}
