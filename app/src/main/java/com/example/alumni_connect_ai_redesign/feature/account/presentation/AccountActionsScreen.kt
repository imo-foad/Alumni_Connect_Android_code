package com.example.alumni_connect_ai_redesign.feature.account.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * إجراءات الحساب: تبديل الهوية أو تسجيل الخروج.
 *
 * ملاحظة: النصوص مكتوبة عربي مباشرة هنا عشان الملف يبقى مستقل. لما تستقر،
 * انقلها لـstrings.xml زي باقي الشاشات (مش شرط لدورة التشغيل الحالية).
 */
@Composable
fun AccountActionsScreenRoute(
    viewModel: AccountActionsViewModel,
    onBack: () -> Unit,
    onSwitchIdentity: () -> Unit,
    onSignedOut: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) onSignedOut()
    }

    AccountActionsScreen(
        state = state,
        onBack = onBack,
        onSwitchIdentity = onSwitchIdentity,
        onRequestSignOut = viewModel::openSignOutConfirm,
        onDismissSignOut = viewModel::dismissSignOutConfirm,
        onConfirmSignOut = viewModel::confirmSignOut
    )
}

@Composable
fun AccountActionsScreen(
    state: AccountActionsUiState,
    onBack: () -> Unit,
    onSwitchIdentity: () -> Unit,
    onRequestSignOut: () -> Unit,
    onDismissSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "الحساب", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(
            text = "من هنا تبدّل الهوية اللي شغال بيها، أو تخرج من الحساب.",
            fontSize = 13.sp
        )

        Button(onClick = onSwitchIdentity, modifier = Modifier.fillMaxWidth()) {
            Text("تبديل الهوية")
        }

        OutlinedButton(
            onClick = onRequestSignOut,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("تسجيل الخروج")
        }

        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("رجوع")
        }
    }

    if (state.confirmSignOut) {
        AlertDialog(
            onDismissRequest = onDismissSignOut,
            title = { Text("تسجيل الخروج؟") },
            text = { Text("هترجع لشاشة الدخول، وهتحتاج تدخل تاني بنفس البريد.") },
            confirmButton = {
                TextButton(onClick = onConfirmSignOut, enabled = !state.isSubmitting) {
                    Text("خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSignOut) { Text("إلغاء") }
            }
        )
    }
}
