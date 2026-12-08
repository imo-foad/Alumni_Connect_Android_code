package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/** خلية في شبكة الأرقام. [emphasis] بتلوّن الرقم بالنحاسي (`.brass`) أو تخفّفه (`.mut`). */
data class AppStat(
    val value: String,
    val label: String,
    val emphasis: AppStatEmphasis = AppStatEmphasis.NORMAL
)

enum class AppStatEmphasis { NORMAL, BRASS, MUTED }

/**
 * شبكة الأرقام (`.stats`): عمودين، خلفية الشبكة `--line` وفاصل ١dp بين الخلايا،
 * حد ١dp وحواف ١٤dp. الرقم mono ٢١dp والوصف ١٠.٥dp.
 */
@Composable
fun AppStatsGrid(
    stats: List<AppStat>,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.line)
            .border(1.dp, palette.line, shape),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        stats.chunked(2).forEach { rowStats ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                rowStats.forEach { stat ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(palette.card)
                            .padding(horizontal = 13.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = stat.value,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Medium,
                            color = when (stat.emphasis) {
                                AppStatEmphasis.NORMAL -> palette.ink
                                AppStatEmphasis.BRASS -> palette.brass
                                AppStatEmphasis.MUTED -> palette.inkQuaternary
                            }
                        )
                        Text(text = stat.label, fontSize = 10.5.sp, color = palette.inkTertiary)
                    }
                }
                if (rowStats.size == 1) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight().background(palette.card)) {}
                }
            }
        }
    }
}
