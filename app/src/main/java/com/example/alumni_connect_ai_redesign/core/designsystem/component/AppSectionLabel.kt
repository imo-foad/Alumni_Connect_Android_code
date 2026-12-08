package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * عنوان قسم عربي (`.lbl.ar`): نص ١١.٥dp بوزن ٦٠٠ بلون `--ink-2`، وبعده خط
 * رفيع بيمتد لآخر السطر. الهوامش ١٤dp فوق و٨dp تحت زي المستند.
 */
@Composable
fun AppSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 14.dp,
    bottomPadding: Dp = 8.dp
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = bottomPadding),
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
