package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * دايرة اختيار (`.radio`): ١٨dp بحد ١.٥dp، ولما تكون مختارة الحد `--ink`
 * وجواها دايرة ٨dp بنفس اللون.
 */
@Composable
fun AppRadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .border(
                width = 1.5.dp,
                color = if (selected) palette.ink else palette.line,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(palette.ink)
            )
        }
    }
}

/**
 * مربع إقرار (`.check`): ١٧dp بنصف قطر ٤dp، ولما يكون محدَّد بيبقى بخلفية
 * `--ink` وعلامة صح بيضاء ١١dp.
 */
@Composable
fun AppCheckIndicator(
    checked: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Box(
        modifier = modifier
            .size(17.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (checked) palette.ink else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (checked) palette.ink else palette.line,
                shape = RoundedCornerShape(4.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Image(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

/**
 * سطر إقرار: مربع + نص ١١.٥dp بلون `--ink-2` وارتفاع سطر ١٨dp.
 * السطر كله قابل للضغط، مش المربع بس.
 */
@Composable
fun AppConsentRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start
    ) {
        AppCheckIndicator(checked = checked, modifier = Modifier.padding(top = 2.dp))
        Spacer(modifier = Modifier.width(11.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 18.sp),
            color = palette.inkSecondary
        )
    }
}
