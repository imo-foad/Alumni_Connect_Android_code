package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * `.toggle`: ٣٨×٢٢dp، الخلفية `--ink` لما يكون مفتوح و`--paper-2` لما يكون مقفول،
 * والمقبض دايرة ١٦dp. نفس شكل مفتاح الإعدادات بس بيتضغط عليه.
 */
@Composable
fun AppToggle(
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalAppPalette.current

    Box(
        modifier = modifier
            .size(width = 38.dp, height = 22.dp)
            .clip(CircleShape)
            .background(if (on) palette.ink else palette.paperSecondary)
            .border(1.dp, if (on) palette.ink else palette.line, CircleShape)
            .clickable(enabled = enabled, role = Role.Switch) { onToggle(!on) },
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(palette.card)
        )
    }
}
