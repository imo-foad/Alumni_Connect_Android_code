package com.example.alumni_connect_ai_redesign.feature.notifications.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification
import com.example.alumni_connect_ai_redesign.domain.model.NotificationKind

/**
 * شاشة ٣٥ — الإشعارات.
 *
 * العنوان وفعل "قراءة الكل" في الشريط العلوي، والقائمة متجمّعة بالأيام.
 * لون النقطة بيقول نوع الإشعار وهو غير مقروء، وبتبقى رمادية لما يتقري —
 * ده نفس اللي التصميم بيعرضه (٣ ملوّنة النهاردة، ٢ رمادية إمبارح).
 */
@Composable
fun NotificationsScreenRoute(
    viewModel: NotificationsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // الأحداث بتوصل مرة واحدة عبر القناة، مش من الحالة.
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            val messageRes = when (event) {
                is NotificationsEvent.Notice -> R.string.ntf_marked_all
                is NotificationsEvent.Failure -> event.error.messageRes()
            }
            Toast.makeText(context, plainString(context, messageRes), Toast.LENGTH_SHORT).show()
        }
    }

    NotificationsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onMarkAllRead = viewModel::markAllRead,
        onOpenNotification = viewModel::markRead,
        onLoadMore = viewModel::loadMore
    )
}

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenNotification: (String) -> Unit,
    onLoadMore: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.ntf_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back),
            trailing = {
                MarkAllAction(
                    enabled = state.hasUnread && !state.isMarkingAll,
                    onClick = onMarkAllRead
                )
            }
        )

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            state.isEmpty -> EmptyContent()

            else -> NotificationsContent(
                groups = state.groups,
                hasMore = state.hasMore,
                onOpenNotification = onOpenNotification,
                onLoadMore = onLoadMore
            )
        }
    }
}

/** فعل الشريط العلوي `.act`: نص أزرق ١٢.٥dp، ومعطّل لما مفيش غير مقروء. */
@Composable
private fun MarkAllAction(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current

    Text(
        text = appString(R.string.ntf_mark_all),
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (enabled) palette.primary else palette.inkQuaternary,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

/** الحالة الفاضية: أيقونة الجرس، عنوان، سطر توضيحي، وتلميح "داخل التطبيق فقط". */
@Composable
private fun ColumnScope.EmptyContent() {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                bottom = AppSpacing.lg
            )
    ) {
        AppEmptyState(
            icon = R.drawable.ic_bell,
            title = appString(R.string.ntf_empty_title),
            body = appString(R.string.ntf_empty_body)
        )
        InAppHint()
    }
}

@Composable
private fun ColumnScope.NotificationsContent(
    groups: List<NotificationGroup>,
    hasMore: Boolean,
    onOpenNotification: (String) -> Unit,
    onLoadMore: () -> Unit
) {
    // القائمة lazy: الصفوف بتترسم على قد اللي ظاهر، وكل صف بمفتاح id ثابت
    // عشان إضافة إشعار أو قراءة واحد ما تعيدش رسم الباقي.
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .screenBottomInset(),
        contentPadding = PaddingValues(
            start = AppSpacing.screenGutter,
            end = AppSpacing.screenGutter,
            bottom = AppSpacing.lg
        )
    ) {
        groups.forEachIndexed { groupIndex, group ->
            item(key = "label-${group.day.name}") {
                AppSectionLabel(
                    text = group.day.label(),
                    topPadding = if (groupIndex == 0) 4.dp else 14.dp,
                    bottomPadding = 8.dp
                )
            }

            itemsIndexed(
                items = group.items,
                key = { _, item -> item.id }
            ) { index, item ->
                NotificationRow(
                    item = item,
                    isFirst = index == 0,
                    isLast = index == group.items.lastIndex,
                    onClick = { onOpenNotification(item.id) }
                )
            }
        }

        if (hasMore) {
            item(key = "load-more") {
                Text(
                    text = appString(R.string.ntf_load_more),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalAppPalette.current.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clickable(role = Role.Button, onClick = onLoadMore)
                        .padding(vertical = 8.dp)
                )
            }
        }

        item(key = "hint") {
            InAppHint()
        }
    }
}

/**
 * صف واحد جوه كارت اليوم.
 *
 * التصميم بيرسم كارت واحد لكل يوم بحدود وحواف مدوّرة، فالصف الأول والأخير
 * هما اللي بيرسموا الحدود والحواف، والصفوف اللي في النص بترسم الخطين الجانبيين
 * بس. النتيجة نفس شكل الكارت، لكن كل صف عنصر مستقل في القائمة الـ lazy.
 */
@Composable
private fun NotificationRow(
    item: AppNotification,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(14.dp)
        isFirst -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
        isLast -> RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
        else -> RectangleShape
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = palette.card, shape = shape)
            .then(
                if (isFirst || isLast) {
                    Modifier.border(width = 1.dp, color = palette.line, shape = shape)
                } else {
                    Modifier.drawBehind {
                        val stroke = 1.dp.toPx()
                        drawLine(palette.line, Offset(0f, 0f), Offset(0f, size.height), stroke)
                        drawLine(
                            palette.line,
                            Offset(size.width, 0f),
                            Offset(size.width, size.height),
                            stroke
                        )
                    }
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(item.dotColor(palette))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 13.5.sp,
                    lineHeight = 18.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = item.body,
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkTertiary
                )
            }
        }

        if (!isLast) {
            HorizontalDivider(thickness = 1.dp, color = palette.lineSubtle)
        }
    }
}

/** تلميح أسفل القائمة: الإشعارات داخل التطبيق فقط. */
@Composable
private fun InAppHint() {
    Text(
        text = appString(R.string.ntf_hint),
        fontSize = 10.5.sp,
        lineHeight = 16.8.sp,
        color = LocalAppPalette.current.inkTertiary,
        modifier = Modifier.padding(top = 12.dp)
    )
}

/** لون النقطة: نوع الإشعار لو غير مقروء، ورمادي لو مقروء (زي التصميم). */
private fun AppNotification.dotColor(palette: AppPalette): Color {
    if (isRead) return palette.inkQuaternary
    return when (kind) {
        NotificationKind.APPLICATION_STATUS -> palette.brass
        NotificationKind.WAITLIST_PROMOTION -> palette.success
        NotificationKind.RECOMMENDATION -> palette.info
        NotificationKind.CV_ANALYSIS -> palette.inkQuaternary
        NotificationKind.POST_COMMENT -> palette.inkQuaternary
    }
}

@Composable
private fun NotificationDayGroup.label(): String = appString(
    when (this) {
        NotificationDayGroup.TODAY -> R.string.ntf_today
        NotificationDayGroup.YESTERDAY -> R.string.ntf_yesterday
        NotificationDayGroup.EARLIER -> R.string.ntf_earlier
    }
)
