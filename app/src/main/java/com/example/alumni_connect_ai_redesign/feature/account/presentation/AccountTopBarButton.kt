package com.example.alumni_connect_ai_redesign.feature.account.presentation

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.alumni_connect_ai_redesign.R

/**
 * زر الحساب في شريط اللوحة (شركة/إدارة). الشاشتين دول معندهمش تبويب ملف
 * شخصي، فالزر ده هو الباب الوحيد للخروج وتبديل الهوية.
 */
@Composable
fun AccountTopBarButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_user),
            contentDescription = "الحساب",
            modifier = Modifier.size(22.dp)
        )
    }
}
