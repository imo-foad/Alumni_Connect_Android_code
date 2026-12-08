package com.example.alumni_connect_ai_redesign.feature.verify.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * القطع المشتركة بين شاشتي تأكيد البريد (٠٥ و٠٦).
 *
 * كل المقاسات والألوان هنا مأخوذة من مستند التصميم نفسه (HTML/CSS)،
 * مش بالقياس من صورة: الـ ١px في المستند = ١dp هنا.
 */

/** الهامش الجانبي في `.bd` — ٢٠dp. */
internal val VerifyGutter = 20.dp

/** نصف قطر الكروت `--r3` — ١٤dp. */
internal val VerifyCardRadius = 14.dp

/** ارتفاع الزر `.btn` — ٤٦dp. */
internal val VerifyButtonHeight = 46.dp

/** ألوان التصميم اللي مش في لوحة التطبيق (الحالات: معلّق / مؤكّد). */
internal val VerifyBlueBackground = Color(0xFFE9F2FA)
internal val VerifyBadgeBorder = Color(0x2E1E5A99)
internal val VerifyBrass = Color(0xFFB0822C)
internal val VerifyBrassText = Color(0xFF7E5F1D)
internal val VerifyBrassBorder = Color(0x529B7629)
internal val VerifyBrassBackground = Color(0x149B7629)
internal val VerifySage = Color(0xFF1C7A5E)
internal val VerifySageBorder = Color(0x472B6A5B)
internal val VerifySageBackground = Color(0x0F2B6A5B)
internal val VerifyCheckBackground = Color(0x171C7A5E)
internal val VerifyCheckBorder = Color(0x421C7A5E)

/** لون نص لافتة المعلومات الهادئة — `--ink-2` في التصميم. */
internal val VerifyQuietBannerText = Color(0xFF3B4C61)

/** خلفية الزر المقفول `.btn.dis` — `--paper-2` في التصميم. */
internal val VerifyDisabledButtonBackground = Color(0xFFE4EAF2)

/** لون فاصل الصفوف `.lrow` — `--line-2` في التصميم. */
internal val VerifyRowDividerColor = Color(0xFFEAF0F6)

/**
 * حد متقطّع بحواف مدوّرة — التصميم بيرسم كروت الحالة بحد `dashed`.
 *
 * Compose مفيهاش `border(style = dashed)` جاهزة، فبنرسمها بـ `drawBehind`
 * بمسار متقطّع (٣dp شرطة و٢dp فراغ زي المستند)، والرسم جوّه حدود العنصر
 * فمش بيغيّر مقاسه.
 */
internal fun Modifier.dashedRoundedBorder(
    color: Color,
    radius: Dp = VerifyCardRadius,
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

/**
 * الشريط العلوي: زر واحد على اليمين (رجوع في ٠٥، إغلاق في ٠٦) والعنوان جنبه.
 *
 * `.bar` في المستند: ارتفاع ٥٤، حشو ١٢ يمين و١٦ شمال، والزر ٣٦×٣٦
 * بأيقونة ٢١dp.
 */
@Composable
internal fun VerifyTopBar(
    title: String,
    onAction: () -> Unit,
    @DrawableRes actionIcon: Int,
    actionDescription: String
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(start = 6.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAction),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = actionIcon),
                contentDescription = actionDescription,
                tint = palette.ink,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.ink
        )
    }
}

/**
 * عنوان قسم (`.lbl.ar`): نص ١١.٥dp بوزن ٦٠٠ بلون `--ink-2`، وبعده خط رفيع
 * بيمتد لآخر السطر — زي "الخطوات" و"بعد ذلك".
 */
@Composable
internal fun VerifySectionLabel(text: String) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.inkSecondary
        )
        Spacer(modifier = Modifier.width(9.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(palette.line)
        )
    }
}

/**
 * كارت الحالة: خلفية `--paper` وحد متقطّع — نفس الشكل في الشاشتين.
 */
@Composable
internal fun VerifyStatusCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 11.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(VerifyCardRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.paper)
            .dashedRoundedBorder(color = palette.line)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        content = content
    )
}

/** نغمة شارة الحالة: برتقالي "معلّق" وأخضر "مؤكّد". */
internal enum class VerifyPillTone { WARN, OK }

/**
 * شارة الحالة (`.st`): نص ١٠.٥dp بوزن ٦٠٠ ونقطة ٦dp قبله.
 */
@Composable
internal fun VerifyStatusPill(text: String, tone: VerifyPillTone) {
    val textColor = when (tone) {
        VerifyPillTone.WARN -> VerifyBrassText
        VerifyPillTone.OK -> VerifySage
    }
    val borderColor = when (tone) {
        VerifyPillTone.WARN -> VerifyBrassBorder
        VerifyPillTone.OK -> VerifySageBorder
    }
    val backgroundColor = when (tone) {
        VerifyPillTone.WARN -> VerifyBrassBackground
        VerifyPillTone.OK -> VerifySageBackground
    }
    val dotColor = when (tone) {
        VerifyPillTone.WARN -> VerifyBrass
        VerifyPillTone.OK -> VerifySage
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(5.dp))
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

/**
 * سطر خطوة مرقّمة في شاشة ٠٥: رقم `mono` بلون `--brass` على اليمين،
 * نص ووصف، وأيقونة ١٦dp بلون `--ink-4` على الشمال.
 *
 * [flipIcon] بيلفّ الأيقونة ١٨٠ درجة (الخطوة ٠٣ بتستخدم نفس سهم الخطوة ٠٢
 * مقلوب، زي المستند).
 */
@Composable
internal fun VerifyStepRow(
    index: String,
    title: String,
    subtitle: String,
    @DrawableRes icon: Int,
    flipIcon: Boolean = false
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = VerifyBrass
        )
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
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
        Spacer(modifier = Modifier.width(11.dp))
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = palette.inkQuaternary,
            modifier = Modifier
                .size(16.dp)
                .then(if (flipIcon) Modifier.rotate(180f) else Modifier)
        )
    }
}

/**
 * مربّع أيقونة ٣٢dp بحواف ١١dp وحد `--line` — صفوف شاشة ٠٦.
 */
@Composable
internal fun VerifyTileIcon(@DrawableRes icon: Int) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(palette.card)
            .border(1.dp, palette.line, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = palette.inkSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * زر ثانوي بعرض كامل — بيستخدم في "إعادة إرسال الرابط" بحالتيه:
 * مقفول (خلفية `--paper-2` ونص `--ink-3`) ومفتوح (خلفية بيضاء وحد).
 *
 * مش `AppButton` لأن التصميم بيدي الحالة المقفولة شكلاً خاصاً
 * (`.btn.dis`) مش موجود في نظام التصميم.
 */
@Composable
internal fun VerifyResendButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)
    val background = if (enabled) palette.card else VerifyDisabledButtonBackground
    val borderColor = palette.line
    val textColor = if (enabled) palette.ink else palette.inkTertiary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(VerifyButtonHeight)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = textColor
        )
    }
}

/** فاصل رأسي صغير بلون `--line` — بين صفوف الخطوات. */
@Composable
internal fun VerifyRowDivider() {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(VerifyRowDividerColor)
    )
}

/** نص الشارة تحت زر إعادة الإرسال — بلون `--clay` في الفشل، و`--ink-3` غيره. */
@Composable
internal fun VerifyMessageText(text: String, isError: Boolean) {
    val palette = LocalAppPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
        color = if (isError) palette.error else palette.inkTertiary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    )
}

/** مسافة مشتركة قبل الأزرار في الشاشتين — ١٦dp. */
internal val VerifyButtonTopGap = 16.dp

/** ترتيب مشترك: صف بعنصرين على الطرفين (`.split`). */
@Composable
internal fun VerifySplitRow(start: @Composable () -> Unit, end: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        start()
        end()
    }
}

