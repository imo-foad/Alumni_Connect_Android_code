package com.example.alumni_connect_ai_redesign.feature.recommendations.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStrip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStripItem
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.recommendationKindLabel
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity

/**
 * تبويبات الفلتر المصغّرة (`.tabs.mini`) — بترسم بـ [AppTabStrip] المشترك.
 */
@Composable
internal fun RecommendationFilterTabs(
    selected: RecommendationFilter,
    onSelect: (RecommendationFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    AppTabStrip(
        items = RecommendationFilter.entries.map { filter ->
            AppTabStripItem(
                label = appString(filter.labelRes()),
                selected = filter == selected,
                onClick = { onSelect(filter) }
            )
        },
        modifier = modifier,
        fontSize = 11.5.sp,
        itemSpacing = 14.dp,
        labelBottomPadding = 7.dp
    )
}

/**
 * كارت توصية (الإطار ١٩): مربّع الجهة، المسمى، "الجهة · النوع"، شرائح المهارات
 * أو شارة الحالة، وفاصل رأسي قبله درجة التوافق.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun RecommendationCard(
    item: RecommendedOpportunity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(13.dp)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        AppAvatar(
            initial = item.organizationInitial,
            size = 40.dp,
            shape = AppAvatarShape.SQUARE,
            background = item.avatarTint?.let { Color(it) }
        )

        Spacer(modifier = Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.3.sp
                ),
                color = palette.ink
            )
            Text(
                text = item.organizationName + " · " +
                    recommendationKindLabel(item.kind),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 17.8.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )

            if (item.skills.isNotEmpty()) {
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.skills.forEach { skill ->
                        RecommendationSkillChip(text = skill)
                    }
                }
            }

            val badge = item.badge
            if (badge != null) {
                Spacer(modifier = Modifier.height(7.dp))
                AppStatusPill(
                    text = appString(badge.labelRes()),
                    tone = badge.tone()
                )
            }
        }

        // الفاصل الرأسي + درجة التوافق، وارتفاعهم بطول أطول عنصر في الصف.
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .width(1.dp)
                .fillMaxHeight()
                .background(AppTokens.Line2)
        )

        Column(
            modifier = Modifier.padding(start = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = item.matchScore.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AppFontFamily.mono,
                    letterSpacing = (-0.02).sp
                ),
                color = AppTokens.BrassText
            )
            Text(
                text = appString(R.string.recommendations_match),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontFamily = AppFontFamily.mono,
                    letterSpacing = 0.85.sp
                ),
                color = palette.inkTertiary
            )
        }
    }
}

/** شريحة مهارة صغيرة على الكارت — المستند بيكتبها ١٠dp مش ١١. */
@Composable
private fun RecommendationSkillChip(text: String) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = Modifier
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.inkSecondary
        )
    }
}

/**
 * حوار تأكيد "مش مهتم" — نفس شكل حوارات الحذف في باقي الشاشات، ومش مرسوم في
 * الإطارات (زي حوارات الأدمن). الإجراء مش مدمّر: الفرصة نفسها مش بتتحذف.
 */
@Composable
internal fun RecommendationDismissDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(R.string.rec_dismiss_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
        },
        text = {
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = appString(R.string.rec_dismiss_body),
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = palette.inkSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = appString(R.string.rec_dismiss_confirm),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.co_cancel),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkTertiary
                )
            }
        }
    )
}
