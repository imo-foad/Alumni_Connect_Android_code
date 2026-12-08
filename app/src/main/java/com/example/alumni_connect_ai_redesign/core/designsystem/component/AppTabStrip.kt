package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * عنصر واحد في شريط التبويبات النصية.
 *
 * @param label النص الظاهر (ممكن يكون فيه عدد، زي "مهارات ٣").
 * @param selected هل ده التبويب المختار.
 * @param onClick بيتنادى لما يتضغط.
 */
data class AppTabStripItem(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

/**
 * شريط تبويبات نصي (`.tabs` و`.tabs.mini`) — المكان الوحيد اللي بيرسم التبويبات
 * النصية في التطبيق كله.
 *
 * الشكل من التصميم: خط سفلي ١dp بلون `--line` على عرض الشريط كله، والتبويب
 * المختار تحته خط ٢dp بلون `--blue` بعرض التبويب نفسه (مش بعرض الشريط)،
 * والتبويبات بعرض نصها مع مسافة بينها.
 *
 * **ليه العرض مقاس بالـ Intrinsic:** كل تبويب `Column` جواه النص والخط السفلي،
 * والخط بيعمل `fillMaxWidth()`. من غير `width(IntrinsicSize.Max)` الـ Column
 * بياخد أقصى عرض متاح (بسبب fillMaxWidth جواه)، في أول تبويب ياخد الشريط كله
 * والباقي يتقاس على عرض صفر → النص بيتكسر حرف في كل سطر. ده كان سبب انهيار
 * شريط التبويبات في شاشتي النشاط والتوصيات. مع IntrinsicSize.Max عرض العمود
 * بيبقى على قد أطول سطر في نصه، والخط بيملاه.
 *
 * @param items التبويبات بالترتيب.
 * @param fontSize مقاس الخط (١٢.٥ لـ `.tabs` و١١.٥ لـ `.tabs.mini`).
 * @param itemSpacing المسافة بين التبويبات (٢٠ لـ `.tabs` و١٤ لـ `.tabs.mini`).
 * @param labelBottomPadding المسافة تحت النص قبل الخط (٩ أو ٧).
 */
@Composable
fun AppTabStrip(
    items: List<AppTabStripItem>,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 12.5.sp,
    itemSpacing: Dp = 20.dp,
    labelBottomPadding: Dp = 9.dp
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // الخط السفلي بيترسم الأول (تحت الأطفال) فيبان الخط الأزرق فوقه.
                val stroke = 1.dp.toPx()
                drawRect(
                    color = palette.line,
                    topLeft = Offset(0f, size.height - stroke),
                    size = Size(size.width, stroke)
                )
            }
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0) {
                Box(modifier = Modifier.width(itemSpacing))
            }
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .clickable(role = Role.Tab, onClick = item.onClick)
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (item.selected) palette.ink else palette.inkTertiary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = labelBottomPadding)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(if (item.selected) palette.primary else Color.Transparent)
                )
            }
        }
    }
}
