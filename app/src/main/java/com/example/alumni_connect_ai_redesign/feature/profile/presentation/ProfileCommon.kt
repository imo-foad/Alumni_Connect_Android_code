package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppDimens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppRadius
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * عناصر مشتركة بين شاشات الملف الشخصي (٢٨–٣٣).
 *
 * كل واحدة هنا مأخوذة من قاعدة في مستند التصميم، عشان الخمس شاشات تستخدم نفس
 * المقاسات بدل ما كل واحدة تعرّف أرقامها.
 */

/** `.tile` — مربع أيقونة ٣٤dp في صفوف ٢٨، و٣٨dp في صفوف ٣٣. */
@Composable
fun ProfileTile(
    icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 17.dp,
    tint: Color? = null,
    background: Color? = null,
    borderColor: Color? = null
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(background ?: palette.card)
            .border(1.dp, borderColor ?: palette.line, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = tint ?: palette.inkSecondary,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * زر أيقونة (`.ibtn`): الشكل ٣٦dp جوه مساحة لمس ٤٨dp.
 *
 * التصميم بيرسم الدايرة ٣٦px، وأقل مساحة لمس مسموحة ٤٨dp، فبنجعل الـ Box
 * ٤٨dp والدوايرة ٣٦dp جواه — الشكل زي المستند والمساحة مريحة.
 */
@Composable
fun ProfileIconButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .size(AppDimens.minTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = contentDescription,
                tint = palette.ink,
                modifier = Modifier.size(AppDimens.topBarIconSize)
            )
        }
    }
}

/** `.chev` — سهم الانتقال، بيتقلب مع اتجاه الواجهة لأنه أيقونة مش نص. */
@Composable
fun ProfileChevron(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_chevron_left),
        contentDescription = null,
        tint = LocalAppPalette.current.inkQuaternary,
        modifier = modifier.size(AppDimens.chevronSize)
    )
}

/**
 * صف بيانات للقراءة (زي كارت ٣٠ الأكاديمي): التسمية الصغيرة فوق والقيمة تحتها.
 *
 * مستخدم في ٣٠ لأن التصميم بيعرض `.s` قبل `.t` هناك (عكس صفوف ٢٨).
 */
@Composable
fun ProfileValueRow(
    label: String,
    value: String,
    showDivider: Boolean = true,
    mono: Boolean = false
) {
    val palette = LocalAppPalette.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp
                ),
                color = palette.inkTertiary
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (mono) 12.sp else 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.9.sp,
                    fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default
                ),
                color = palette.ink
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AppTokens.Line2)
            )
        }
    }
}

/**
 * حقل يشبه `.inp` لكنه اختيار (بيفتح منتقي بدل الكتابة): تسمية فوق، صندوق
 * ٤٥dp، قيمة، وسهم. مستخدم في "الحالة الوظيفية" و"الموقع" في ٣٠.
 */
@Composable
fun ProfileChoiceField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: Int? = null,
    enabled: Boolean = true
) {
    val palette = LocalAppPalette.current

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 17.sp
            ),
            color = palette.inkSecondary,
            modifier = Modifier.padding(bottom = 5.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDimens.inputHeight)
                .clip(RoundedCornerShape(AppRadius.small))
                .background(palette.card)
                .border(1.dp, palette.line, RoundedCornerShape(AppRadius.small))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    painter = painterResource(id = leadingIcon),
                    contentDescription = null,
                    tint = palette.inkQuaternary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = palette.ink,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            ProfileChevron()
        }
    }
}

/** تلميح صغير تحت الأقسام (`.hint`). */
@Composable
fun ProfileHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 10.5.sp,
            lineHeight = 16.8.sp
        ),
        color = LocalAppPalette.current.inkTertiary,
        modifier = modifier.padding(top = 4.dp)
    )
}
