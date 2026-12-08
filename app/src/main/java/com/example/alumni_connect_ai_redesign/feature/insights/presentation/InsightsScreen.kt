package com.example.alumni_connect_ai_redesign.feature.insights.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppCard
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.programKindLabel
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights
import com.example.alumni_connect_ai_redesign.domain.model.SkillDemand
import com.example.alumni_connect_ai_redesign.domain.model.SkillGap
import com.example.alumni_connect_ai_redesign.domain.model.SkillGapSeverity
import com.example.alumni_connect_ai_redesign.domain.model.SuggestedLearning

/**
 * شاشة ٢٠ — رؤى مهنية.
 *
 * فجوات المهارات، رسم "الطلب على المهارات" (أعمدة نسبية لعدد الفرص)، ملاحظة
 * مصدر الأرقام، وكارت "تعلّم مقترح" اللي بيفتح تفاصيل البرنامج.
 */
@Composable
fun InsightsScreenRoute(
    viewModel: InsightsViewModel,
    onBack: () -> Unit,
    onOpenProgram: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    InsightsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenProgram = onOpenProgram
    )
}

@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenProgram: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val insights = state.insights

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.insights_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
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

            insights != null -> InsightsContent(
                insights = insights,
                isEmpty = state.isEmpty,
                onOpenProgram = onOpenProgram
            )

            else -> Box(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColumnScope.InsightsContent(
    insights: CareerInsights,
    isEmpty: Boolean,
    onOpenProgram: (String) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
    ) {
        insights.gaps.forEachIndexed { index, gap ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(6.dp))
            }
            SkillGapCard(gap = gap)
        }

        if (isEmpty) {
            Text(
                text = appString(R.string.insights_empty),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        if (insights.demand.isNotEmpty()) {
            AppSectionLabel(text = appString(R.string.insights_demand_label))

            AppCard {
                SkillDemandChart(demand = insights.demand)

                HorizontalDivider(
                    thickness = 1.dp,
                    color = AppTokens.Line2,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = insights.demand.joinToString("  ") { it.openRoles.toString() },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = AppFontFamily.mono
                        ),
                        color = palette.inkTertiary
                    )
                    Text(
                        text = appString(R.string.insights_open_roles),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = AppFontFamily.mono
                        ),
                        color = palette.inkTertiary
                    )
                }
            }

            Text(
                text = appString(R.string.insights_demand_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 16.8.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val suggested = insights.suggested
        if (suggested != null) {
            AppSectionLabel(text = appString(R.string.insights_learning_label))
            SuggestedLearningCard(
                suggested = suggested,
                onClick = { onOpenProgram(suggested.programId) }
            )
        }
    }
}

/** كارت فجوة مهارة: الاسم + السبب + شارة الشدة. */
@Composable
private fun SkillGapCard(gap: SkillGap) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = gap.skill,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.9.sp
                ),
                color = palette.ink
            )
            Text(
                text = gap.note,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 17.8.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        AppStatusPill(
            text = appString(
                when (gap.severity) {
                    SkillGapSeverity.GAP -> R.string.insights_gap_severe
                    SkillGapSeverity.MEDIUM -> R.string.insights_gap_medium
                }
            ),
            tone = when (gap.severity) {
                SkillGapSeverity.GAP -> AppPillTone.BAD
                SkillGapSeverity.MEDIUM -> AppPillTone.WARN
            }
        )
    }
}

/**
 * رسم الأعمدة (`.bars`): ارتفاع كل عمود نسبة من أكبر عدد فرص، والعمود
 * المميّز نحاسي والباقي `--paper-2`، وتحته اختصارات بخط mono.
 */
@Composable
private fun SkillDemandChart(demand: List<SkillDemand>) {
    val palette = LocalAppPalette.current
    val maxRoles = demand.maxOf { it.openRoles }.coerceAtLeast(1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        demand.forEach { entry ->
            val fraction = (entry.openRoles.toFloat() / maxRoles).coerceIn(0.12f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(if (entry.highlighted) AppTokens.Brass else palette.paperSecondary)
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        demand.forEach { entry ->
            Text(
                text = entry.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontFamily = AppFontFamily.mono
                ),
                color = if (entry.highlighted) palette.ink else palette.inkQuaternary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** كارت "تعلّم مقترح": برنامج بيفتح تفاصيله. */
@Composable
private fun SuggestedLearningCard(
    suggested: SuggestedLearning,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        AppAvatar(
            initial = suggested.title.take(1),
            size = 40.dp,
            shape = AppAvatarShape.SQUARE,
            background = AppTokens.AvatarProgram
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggested.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.9.sp
                ),
                color = palette.ink
            )
            Text(
                text = programKindLabel(suggested.kind) + " · " +
                    ArabicDates.latinDayArabicMonth(suggested.startsAt.epochMillis),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp
                ),
                color = palette.inkTertiary
            )
        }

        Icon(
            painter = painterResource(id = R.drawable.ic_chevron_left),
            contentDescription = null,
            tint = palette.inkQuaternary,
            modifier = Modifier.size(15.dp)
        )
    }
}
