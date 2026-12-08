package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * شريحة صلاحية (`.chip`): نص ١١dp، حشو ٤×٩dp، حواف ٦dp.
 *
 * [active] بيعمل `.chip.on` (حد ونص غامقين بوزن ٦٠٠)، و[showCheck] بيضيف
 * علامة صح ١٢dp زي شرائح الصلاحيات في المستند، و[dashed] بيدي الشريحة اللي
 * مش صلاحية أصلية ("لا حاجة لحساب جديد") حداً متقطّعاً.
 */
@Composable
fun AppChip(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    showCheck: Boolean = false,
    dashed: Boolean = false
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(6.dp)
    val contentColor = when {
        dashed -> palette.inkQuaternary
        active -> palette.ink
        else -> palette.inkSecondary
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.card)
            .then(
                if (dashed) {
                    Modifier.dashedRoundedBorder(color = palette.line, radius = 6.dp)
                } else {
                    Modifier.border(1.dp, if (active) palette.ink else palette.line, shape)
                }
            )
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showCheck) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor
            )
        }
    }
}
