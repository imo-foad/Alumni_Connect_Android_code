package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AdminTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.RoleTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.model.UserIdError
import kotlinx.coroutines.flow.Flow

/**
 * هيكل مشترك لشاشات الإدارة: شريط علوي، حالة تحميل/خطأ، محتوى بيتحرك، وشريط إجراءات سفلي
 * ([bottomBar]) أو شريط تبويبات الأدمن لو [activeTab] مش null. الإطارات ٥٢ و٥٣ و٥٥ و٥٦ من غير تبويبات.
 */
@Composable
fun AdminScreenFrame(
    title: String,
    onBack: () -> Unit,
    isLoading: Boolean,
    error: AppError?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    activeTab: AdminTab? = null,
    onSelectTab: (AdminTab) -> Unit = {},
    topTrailing: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val hasBottomChrome = activeTab != null || bottomBar != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = title,
            onBack = onBack,
            backDescription = appString(R.string.action_back),
            trailing = topTrailing
        )

        when {
            isLoading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null -> AppErrorView(error = error, modifier = Modifier.weight(1f), onRetry = onRetry)

            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = AppSpacing.screenGutter,
                        end = AppSpacing.screenGutter,
                        top = AppSpacing.sm,
                        bottom = AppSpacing.lg
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }

        if (bottomBar != null) {
            Box(modifier = Modifier.background(palette.card).screenBottomInset()) { bottomBar() }
        }
        if (activeTab != null) {
            RoleTabBar(tabs = AdminTab.entries, active = activeTab, onTabSelected = onSelectTab)
        }
        if (!hasBottomChrome) {
            Box(modifier = Modifier.screenBottomInset())
        }
    }
}

/** كارت الإدارة (`.card`): أبيض بحد ١dp وحواف ١٤dp. */
@Composable
fun AdminCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 13,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(palette.card, shape)
        .border(width = 1.dp, color = palette.line, shape = shape)

    Column(
        modifier = (if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base)
            .padding(horizontal = horizontalPadding.dp),
        content = content
    )
}

/** نص تلميح صغير (`.hint`). */
@Composable
fun AdminHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        color = LocalAppPalette.current.inkTertiary,
        modifier = modifier.fillMaxWidth()
    )
}

/** عنوان قسم صغير (`.lbl`). */
@Composable
fun AdminSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = LocalAppPalette.current.inkTertiary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

/** جمع أحداث لمرة واحدة بلغة المستخدم: الـlambda عادية مش `@Composable`. */
@Composable
fun <E> AdminEvents(events: Flow<E>, onEvent: suspend (E, (Int) -> Unit) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(events, context) {
        events.collect { event ->
            onEvent(event) { resId ->
                Toast.makeText(context, plainString(context, resId), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

/** حقل السبب متعدد السطور: بتاع "إلزامي" مع نص تلميح، وخطأ تحته لو السبب مش صالح. */
@Composable
fun AdminReasonField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    error: ReasonError?,
    enabled: Boolean,
    optionalLabel: String = appString(R.string.ad_required)
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        optionalLabel = optionalLabel,
        placeholder = placeholder,
        errorMessage = error?.let { appString(it.messageRes()) },
        singleLine = false,
        inputHeight = 96.dp,
        enabled = enabled
    )
}

/** حقل معرّف UUID بخط أحادي ومحاذاة شمال. */
@Composable
fun AdminUuidField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: UserIdError?,
    enabled: Boolean
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = "123e4567-e89b-42d3-a456-426614174000",
        placeholderFontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
        textAlign = androidx.compose.ui.text.style.TextAlign.Left,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Ascii
        ),
        errorMessage = error?.let { appString(it.messageRes()) },
        enabled = enabled
    )
}

fun ReasonError.messageRes(): Int = when (this) {
    ReasonError.REQUIRED -> R.string.ad_err_reason_required
    ReasonError.TOO_SHORT -> R.string.ad_err_reason_short
    ReasonError.TOO_LONG -> R.string.ad_err_reason_long
}

fun UserIdError.messageRes(): Int = when (this) {
    UserIdError.REQUIRED -> R.string.ad_err_uuid_required
    UserIdError.INVALID -> R.string.ad_err_uuid_invalid
}

/** حوار تأكيد لإجراء مدمّر (موافقة حذف حساب، سحب صلاحية أدمن). مش مرسوم في الإطارات. */
@Composable
fun AdminConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = { Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = palette.ink) },
        text = { Text(text = body, fontSize = 13.sp, lineHeight = 20.sp, color = palette.inkSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText, color = palette.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = appString(R.string.co_cancel), color = palette.inkSecondary)
            }
        }
    )
}
