package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.FeedOpportunityCard
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor

/**
 * مبدّل "النشر باسم": بيظهر بس لو فيه جهة مسموحة (شركة موثّقة ودورك فيها OWNER أو RECRUITER).
 * [selectedId] = null يعني الحساب الشخصي. الإعجاب والتعليق والرد بيتبعتوا باسم الهوية المختارة.
 */
@Composable
fun ActingAsBar(
    actors: List<SocialActor>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = appString(R.string.cm_acting_as),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = palette.inkTertiary
        )
        Spacer(modifier = Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            actors.forEach { actor ->
                val id = if (actor.isOrganization) actor.id else null
                val selected = selectedId == id
                val shape = RoundedCornerShape(99.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (selected) palette.primary else palette.card)
                        .border(1.dp, if (selected) palette.primary else palette.line, shape)
                        .clickable(role = Role.RadioButton) { onSelect(id) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (actor.isOrganization) actor.displayName else appString(R.string.cm_acting_as_me),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (selected) palette.card else palette.ink,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** بطاقة فرصة منشورة في التغذية — "قدّم" بيفتح تفاصيل الفرصة (ومنها التقديم). */
@Composable
fun FeedOpportunityCardView(
    card: FeedOpportunityCard,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(palette.paper),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = card.companyInitial,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appString(R.string.cm_opp_eyebrow, card.companyName),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                color = palette.inkTertiary,
                maxLines = 1
            )
            Text(
                text = card.title,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = palette.ink,
                maxLines = 1
            )
            Text(
                text = card.summary,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                color = palette.inkTertiary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(palette.primary)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = appString(R.string.cm_opp_apply),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                color = palette.card
            )
        }
    }
}
