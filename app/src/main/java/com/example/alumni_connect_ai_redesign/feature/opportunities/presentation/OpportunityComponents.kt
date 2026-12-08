package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.feature.opportunities.domain.DaysLeftStyle
import com.example.alumni_connect_ai_redesign.feature.opportunities.domain.OpportunityFormat

/**
 * القطع المشتركة في حزمة الفرص — كل المقاسات من مستند التصميم
 * (١px = ١dp): كارت الفرصة، حقل البحث، الشريط المقسّم، وأزرار الشريط السفلي.
 */

/** كارت فرصة في القائمة (`.card` بحشو ١٢×١٣ في الإطار ١٠). */
@Composable
internal fun OpportunityCard(
    opportunity: Opportunity,
    onOpen: () -> Unit,
    onToggleSaved: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 13.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AppAvatar(
                initial = opportunity.organizationInitial,
                shape = AppAvatarShape.SQUARE,
                background = opportunity.organizationTint?.let { Color(it) }
            )
            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = opportunity.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.3.sp
                    ),
                    color = palette.ink
                )
                Text(
                    text = opportunitySubtitle(opportunity),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 17.8.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleSaved),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_book),
                    contentDescription = appString(
                        if (opportunity.isSaved) {
                            R.string.opp_unsave_description
                        } else {
                            R.string.opp_save_description
                        }
                    ),
                    tint = if (opportunity.isSaved) AppTokens.Brass else palette.inkQuaternary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = AppTokens.Line2,
            modifier = Modifier.padding(top = 9.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = appString(R.string.opp_deadline_prefix),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = palette.inkTertiary
                )
                Text(
                    text = ArabicDates.deadlineShort(opportunity.deadlineEpochMillis),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = palette.inkTertiary
                )
            }

            AppStatusPill(
                text = appString(
                    if (opportunity.status == OpportunityStatus.OPEN) {
                        R.string.opp_status_open
                    } else {
                        R.string.opp_status_closed
                    }
                ),
                tone = if (opportunity.status == OpportunityStatus.OPEN) {
                    AppPillTone.OK
                } else {
                    AppPillTone.BAD
                }
            )
        }
    }
}

/** "Nile Analytics · القاهرة · يتطلب CV" — الوصف تحت العنوان. */
@Composable
private fun opportunitySubtitle(opportunity: Opportunity): String {
    val parts = mutableListOf(opportunity.organizationName, opportunity.location)
    if (opportunity.requiresCv) {
        parts += appString(R.string.opp_requires_cv)
    }
    return parts.joinToString(" · ")
}

/** حقل البحث (`.inp`): ارتفاع ٤٥، حشو ١٢، أيقونة ١٧ بلون `--ink-4`. */
@Composable
internal fun OpportunitySearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(45.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_search),
            contentDescription = null,
            tint = palette.inkQuaternary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = appString(R.string.opp_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = palette.inkQuaternary
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = palette.ink
                ),
                cursorBrush = SolidColor(palette.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** الشريط المقسّم (`.seg`): وظائف / تدريب داخلي / برامج. */
@Composable
internal fun OpportunitySegmented(
    selected: OpportunityKind,
    onSelect: (OpportunityKind) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(9.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
    ) {
        OpportunityKind.values().forEachIndexed { index, kind ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.line)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (kind == selected) palette.primary else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(kind) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = appString(
                        when (kind) {
                            OpportunityKind.JOB -> R.string.opp_seg_jobs
                            OpportunityKind.INTERNSHIP -> R.string.opp_seg_internships
                            OpportunityKind.PROGRAM -> R.string.opp_seg_programs
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (kind == selected) Color.White else palette.inkTertiary
                )
            }
        }
    }
}

/** شريحة قابلة للضغط (`.chip`) — مع أيقونة اختيارية. */
@Composable
internal fun OpportunityChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(6.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = if (active) palette.ink else palette.line, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = if (active) palette.ink else palette.inkSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (active) palette.ink else palette.inkSecondary
        )
    }
}

/** زر أيقونة في الشريط السفلي (`.btn` بعرض ٥٢dp). */
@Composable
internal fun OpportunityIconButton(
    @DrawableRes icon: Int,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 46.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** الزر الأساسي في الشريط السفلي (`.btn.pri`) — معطّل بيبقى رمادي. */
@Composable
internal fun OpportunityPrimaryButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(if (enabled) palette.primary else AppTokens.Paper2)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (enabled) Color.White else palette.inkTertiary
        )
    }
}

/** "متبقٍ 30 يومًا" — المثنّى العربي، و"انتهى الموعد" بعد الفوات. */
@Composable
internal fun daysLeftText(days: Int): String = when (OpportunityFormat.daysLeftStyle(days)) {
    DaysLeftStyle.EXPIRED -> appString(R.string.opp_days_left_expired)
    DaysLeftStyle.ONE -> appString(R.string.opp_days_left_one)
    DaysLeftStyle.TWO -> appString(R.string.opp_days_left_two)
    DaysLeftStyle.MANY -> appString(R.string.opp_days_left_many_prefix) +
        days.toString() +
        appString(R.string.opp_days_left_many_suffix)
}
