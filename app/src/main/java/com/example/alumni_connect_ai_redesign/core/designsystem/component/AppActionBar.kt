package com.example.alumni_connect_ai_redesign.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette

/**
 * شريط إجراءات سفلي (`.actionbar`): حد علوي `--line`، حشو ١٠/١٨/١٢،
 * ومسافة ١٠dp بين الأزرار. الأزرار بتتمرّر بالـ weight اللي التصميم بيحدده
 * (شاشة ١٢: "إلغاء" ١ و"مراجعة وتقديم" ١.٦).
 */
@Composable
fun AppActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.card)
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.line)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
