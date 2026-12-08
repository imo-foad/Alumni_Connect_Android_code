package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/** نغمة اللافتة: هادئة (معلومات) أو خطأ. */
enum class AppBannerTone { QUIET, BAD }

/**
 * لافتة نصية (`.banner`): أيقونة ١٥dp ونص ١١.٥dp بارتفاع سطر ١.٦،
 * حشو ١١×١٢dp وحواف ١٠dp.
 *
 * [AppBannerTone.QUIET] هي `.banner.quiet`: خلفية `--blue-bg` وحد `--line`
 * ونص `--ink-2` (زي ملاحظة الصلاحيات). [AppBannerTone.BAD] للخطأ.
 */
@Composable
fun AppBanner(
    text: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    tone: AppBannerTone = AppBannerTone.QUIET
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)
    val borderColor = if (tone == AppBannerTone.BAD) AppTokens.ClayBorder else palette.line
    val backgroundColor = if (tone == AppBannerTone.BAD) AppTokens.ClayBg else AppTokens.BlueBg
    val textColor = if (tone == AppBannerTone.BAD) palette.error else palette.inkSecondary
    val iconColor = if (tone == AppBannerTone.BAD) palette.error else palette.inkTertiary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Box(modifier = Modifier.padding(top = 1.dp)) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 18.4.sp
            ),
            color = textColor
        )
    }
}
