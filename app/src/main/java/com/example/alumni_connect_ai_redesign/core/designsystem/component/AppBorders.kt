package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * حد متقطّع بحواف مدوّرة — التصميم بيرسم كروت الحالة والشرائح بحد `dashed`.
 *
 * Compose مفيهاش `border(style = dashed)` جاهزة، فبنرسمها بـ `drawBehind`
 * بمسار متقطّع (٣dp شرطة و٢dp فراغ زي المستند)، والرسم جوّه حدود العنصر
 * فمش بيغيّر مقاسه.
 */
fun Modifier.dashedRoundedBorder(
    color: Color,
    radius: Dp = 14.dp,
    strokeWidth: Dp = 1.dp
): Modifier = this.drawBehind {
    val stroke = strokeWidth.toPx()
    val dash = 3.dp.toPx()
    val gap = 2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)
        )
    )
}
