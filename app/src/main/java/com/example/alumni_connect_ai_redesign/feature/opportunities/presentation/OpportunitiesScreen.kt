package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.feature.opportunities.domain.OpportunitySort

/** الهامش الجانبي في `.bd` — ٢٠dp. */
private val OpportunitiesGutter = 20.dp

/** مسار شاشة قائمة الفرص — الحالة من الـ ViewModel والتنقّل من برّه. */
@Composable
fun OpportunitiesScreenRoute(
    viewModel: OpportunitiesViewModel,
    onOpenOpportunity: (String) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    OpportunitiesScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onKindChange = viewModel::onKindChange,
        onToggleSort = viewModel::toggleSort,
        onToggleFilters = viewModel::toggleFilters,
        onToggleSavedOnly = viewModel::toggleSavedOnly,
        onToggleOpenOnly = viewModel::toggleOpenOnly,
        onToggleCvOnly = viewModel::toggleCvOnly,
        onToggleSaved = viewModel::toggleSaved,
        onOpenOpportunity = onOpenOpportunity,
        onRetry = viewModel::retry,
        onSelectTab = onSelectTab,
        modifier = modifier
    )
}

/**
 * قائمة الفرص (الإطار ١٠): عنوان وعدد النتائج، بحث، شريط مقسّم بالنوع،
 * شرائح الترتيب/التصفية/المحفوظة، وعنوان قسم بعدد الفرص المفتوحة.
 *
 * الشاشة مالهاش شريط علوي في المستند — العنوان جوه جسم الشاشة.
 */
@Composable
fun OpportunitiesScreen(
    state: OpportunitiesUiState,
    onQueryChange: (String) -> Unit,
    onKindChange: (OpportunityKind) -> Unit,
    onToggleSort: () -> Unit,
    onToggleFilters: () -> Unit,
    onToggleSavedOnly: () -> Unit,
    onToggleOpenOnly: () -> Unit,
    onToggleCvOnly: () -> Unit,
    onToggleSaved: (String) -> Unit,
    onOpenOpportunity: (String) -> Unit,
    onRetry: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.card)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = OpportunitiesGutter)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = appString(R.string.opp_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.23).sp
                    ),
                    color = palette.ink
                )
                Text(
                    text = state.visible.size.toString() + appString(R.string.opp_results_suffix),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = palette.inkTertiary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OpportunitySearchField(query = state.query, onQueryChange = onQueryChange)

            Spacer(modifier = Modifier.height(10.dp))
            OpportunitySegmented(selected = state.kind, onSelect = onKindChange)

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OpportunityChip(
                    text = appString(
                        if (state.sort == OpportunitySort.NEWEST) {
                            R.string.opp_sort_newest
                        } else {
                            R.string.opp_sort_deadline
                        }
                    ),
                    active = true,
                    onClick = onToggleSort,
                    icon = R.drawable.ic_chevron_left
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OpportunityChip(
                        text = appString(R.string.opp_filter),
                        active = state.showFilters || state.openOnly || state.cvOnly,
                        onClick = onToggleFilters,
                        icon = R.drawable.ic_filter
                    )
                    OpportunityChip(
                        text = appString(R.string.opp_saved),
                        active = state.savedOnly,
                        onClick = onToggleSavedOnly,
                        icon = R.drawable.ic_book
                    )
                }
            }

            if (state.showFilters) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpportunityChip(
                        text = appString(R.string.opp_filter_open_only),
                        active = state.openOnly,
                        onClick = onToggleOpenOnly
                    )
                    OpportunityChip(
                        text = appString(R.string.opp_filter_cv),
                        active = state.cvOnly,
                        onClick = onToggleCvOnly
                    )
                }
            }

            AppSectionLabel(
                text = appString(R.string.opp_section_open_prefix) + state.openCount.toString()
            )

            when {
                state.isLoading -> OpportunitiesLoading()

                error != null -> OpportunitiesError(
                    text = appString(error.messageRes()),
                    onRetry = onRetry
                )

                state.isEmpty -> AppEmptyState(
                    icon = R.drawable.ic_brief,
                    title = appString(R.string.opp_empty_title),
                    body = appString(R.string.opp_empty_body)
                )

                else -> OpportunitiesList(
                    opportunities = state.visible,
                    onToggleSaved = onToggleSaved,
                    onOpenOpportunity = onOpenOpportunity
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        AppTabBar(active = AppTab.OPPORTUNITIES, onTabSelected = onSelectTab)
    }
}

/** كروت الفرص بمسافة ٦dp بينها (`.stack-s`). */
@Composable
private fun OpportunitiesList(
    opportunities: List<Opportunity>,
    onToggleSaved: (String) -> Unit,
    onOpenOpportunity: (String) -> Unit
) {
    Column {
        opportunities.forEachIndexed { index, opportunity ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(6.dp))
            }
            OpportunityCard(
                opportunity = opportunity,
                onOpen = { onOpenOpportunity(opportunity.id) },
                onToggleSaved = { onToggleSaved(opportunity.id) }
            )
        }
    }
}

/** حالة التحميل. */
@Composable
private fun OpportunitiesLoading() {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = palette.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}

/** حالة الخطأ مع إعادة المحاولة. */
@Composable
private fun OpportunitiesError(text: String, onRetry: () -> Unit) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = palette.inkSecondary
        )
        TextButton(onClick = onRetry) {
            Text(
                text = appString(R.string.home_retry),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primary
            )
        }
    }
}
