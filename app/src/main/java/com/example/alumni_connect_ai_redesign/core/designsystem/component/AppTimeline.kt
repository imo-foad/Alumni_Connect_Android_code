package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * سطر في سجل الحالات: عنوان + ختم زمني جاهز للعرض.
 *
 * [body] سطر الشرح الاختياري اللي المستند بيحطه تحت الختم (شاشتا ١٧ و١٨)،
 * زي "تم حجز مقعدك. ستصلك أي تحديثات عبر الإشعارات."
 */
data class AppTimelineEntry(
    val title: String,
    val stamp: String,
    val highlighted: Boolean = true,
    val body: String? = null
)

/**
 * سجل حالات (`.tl`): خط رأسي ١dp على مسافة ٤dp من البداية، ونقطة ٧dp لكل
 * سطر. النقطة المضيئة نحاسية مملوءة (`.tli.on`)، وغيرها بحد `--ink-4`
 * وخلفية بيضاء، وآخر سطر من غير حشو سفلي.
 */
@Composable
fun AppTimeline(
    entries: List<AppTimelineEntry>,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(modifier = modifier.padding(start = 18.dp)) {
        entries.forEachIndexed { index, entry ->
            val isLast = index == entries.lastIndex

            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(bottom = if (isLast) 0.dp else 14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .fillMaxHeight()
                ) {
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .padding(start = 4.dp, top = 6.dp)
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.line)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(start = 1.dp, top = 5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (entry.highlighted) palette.brass else palette.card)
                            .border(
                                width = 1.5.dp,
                                color = if (entry.highlighted) palette.brass else palette.inkQuaternary,
                                shape = CircleShape
                            )
                    )
                }

                Spacer(modifier = Modifier.width(9.dp))

                Column {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = entry.stamp,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = AppFontFamily.mono
                        ),
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    val body = entry.body
                    if (body != null) {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 18.7.sp
                            ),
                            color = palette.inkSecondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
