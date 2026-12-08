package com.example.alumni_connect_ai_redesign.feature.recommendations.presentation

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.MatchBand
import com.example.alumni_connect_ai_redesign.domain.model.MatchExplanation

private fun MatchBand.labelRes(): Int = when (this) {
    MatchBand.STRONG -> R.string.rec_band_strong
    MatchBand.GOOD -> R.string.rec_band_good
    MatchBand.FAIR -> R.string.rec_band_fair
}

/** رابط "ليه الترشيح ده؟" تحت الكارت، وبيفتح القسم: النسبة والفئة والمهارات والشرح. */
@Composable
internal fun RecommendationWhy(
    matchScore: Int,
    explanation: MatchExplanation,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)

    Column(modifier = modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            text = appString(if (expanded) R.string.rec_why_hide else R.string.rec_why_toggle),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            color = palette.primary,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.paper)
                    .border(1.dp, palette.line, shape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = appString(R.string.rec_why_score, matchScore, appString(explanation.band.labelRes())),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.ink
                )
                SkillsLine(appString(R.string.rec_why_matched), explanation.matchedSkills.map { it.name })
                SkillsLine(appString(R.string.rec_why_missing), explanation.missingSkills.map { it.name })
                explanation.reasons.forEach { reason ->
                    Text(
                        text = "• " + reason,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 16.sp),
                        color = palette.inkTertiary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = explanation.explanationAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 17.sp),
                    color = palette.ink
                )
            }
        }
    }
}

@Composable
private fun SkillsLine(label: String, names: List<String>) {
    val palette = LocalAppPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            color = palette.ink
        )
        Text(
            text = if (names.isEmpty()) appString(R.string.rec_why_none) else names.joinToString("، "),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
            color = palette.inkTertiary
        )
    }
}
