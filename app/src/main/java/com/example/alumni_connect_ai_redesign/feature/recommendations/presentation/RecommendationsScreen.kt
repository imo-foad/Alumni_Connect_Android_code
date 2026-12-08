package com.example.alumni_connect_ai_redesign.feature.recommendations.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity

/**
 * شاشة ١٩ — التوصيات (تبويب).
 *
 * العنوان + عدّاد "3 PICKS" + تبويبات الفلتر + ملاحظة درجة التوافق + كروت
 * التوصيات، وشريط التبويبات تحت. الفلترة بتحصل في المستودع، والشاشة بتعرض
 * نتيجة الصفحة اللي رجعت.
 */
@Composable
fun RecommendationsScreenRoute(
    viewModel: RecommendationsViewModel,
    onOpenRecommendation: (RecommendedOpportunity) -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // تنبيه "مش مهتم" بيعدّي مرة واحدة، ومش بيتخزن في الحالة.
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is RecommendationsEvent.Notice -> {
                    val messageRes = when (event.notice) {
                        RecommendationNotice.REMOVED -> R.string.rec_dismiss_notice_removed
                        RecommendationNotice.FAILED -> R.string.rec_dismiss_notice_failed
                    }
                    Toast.makeText(context, plainString(context, messageRes), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    RecommendationsScreen(
        state = state,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::retry,
        onOpenRecommendation = onOpenRecommendation,
        onToggleExplanation = viewModel::onToggleExplanation,
        onLongPress = viewModel::onRecommendationLongPressed,
        onDismissCancelled = viewModel::onDismissCancelled,
        onNotInterestedConfirmed = viewModel::onNotInterestedConfirmed,
        onSelectTab = onSelectTab
    )
}

@Composable
fun RecommendationsScreen(
    state: RecommendationsUiState,
    onFilterSelected: (RecommendationFilter) -> Unit,
    onRetry: () -> Unit,
    onOpenRecommendation: (RecommendedOpportunity) -> Unit,
    onToggleExplanation: (String) -> Unit,
    onLongPress: (RecommendedOpportunity) -> Unit,
    onDismissCancelled: () -> Unit,
    onNotInterestedConfirmed: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
    ) {
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                AppErrorView(
                    error = error,
                    modifier = Modifier.fillMaxSize(),
                    onRetry = onRetry
                )
            }

            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = appString(R.string.recommendations_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 31.sp,
                            letterSpacing = (-0.01).sp
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = appString(
                            R.string.recommendations_picks,
                            state.picksCount
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = AppFontFamily.mono
                        ),
                        color = palette.inkTertiary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                RecommendationFilterTabs(
                    selected = state.filter,
                    onSelect = onFilterSelected
                )

                Text(
                    text = appString(R.string.recommendations_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 16.8.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 10.dp, bottom = 3.dp)
                )

                Text(
                    text = appString(R.string.recommendations_longpress_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 16.8.sp
                    ),
                    color = palette.inkQuaternary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (state.isEmpty) {
                    Text(
                        text = appString(R.string.recommendations_empty),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        ),
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    state.items.forEachIndexed { index, item ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        RecommendationCard(
                            item = item,
                            onClick = { onOpenRecommendation(item) },
                            onLongClick = { onLongPress(item) }
                        )
                        val explanation = item.explanation
                        if (explanation != null) {
                            RecommendationWhy(
                                matchScore = item.matchScore,
                                explanation = explanation,
                                expanded = state.expandedId == item.id,
                                onToggle = { onToggleExplanation(item.id) }
                            )
                        }
                    }
                }
            }
        }

        val pending = state.pendingDismiss
        if (pending != null) {
            RecommendationDismissDialog(
                title = pending.title,
                onConfirm = onNotInterestedConfirmed,
                onDismiss = onDismissCancelled
            )
        }

        AppTabBar(active = AppTab.RECOMMENDATIONS, onTabSelected = onSelectTab)
    }
}
