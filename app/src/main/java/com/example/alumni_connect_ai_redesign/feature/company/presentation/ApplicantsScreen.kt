package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter

/** متقدمو الشركة (٤٨) وحالتها الفاضية (٤٩). */
@Composable
fun ApplicantsScreenRoute(
    viewModel: ApplicantsViewModel,
    onBack: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onOpenApplicant: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ApplicantsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenTab = onOpenTab,
        onOpenApplicant = onOpenApplicant,
        onFilter = viewModel::onFilterChange,
        onLoadMore = viewModel::loadMore
    )
}

@Composable
fun ApplicantsScreen(
    state: ApplicantsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onOpenApplicant: (String) -> Unit,
    onFilter: (ApplicantFilter) -> Unit,
    onLoadMore: () -> Unit
) {
    val palette = LocalAppPalette.current
    CompanyScreenFrame(
        title = appString(R.string.co_app_title),
        onBack = onBack,
        isLoading = state.isLoading && state.applicants.isEmpty(),
        error = state.error,
        onRetry = onRetry,
        activeTab = CompanyTab.APPLICANTS,
        onSelectTab = onOpenTab,
        topTrailing = {
            Text(text = state.applicants.size.toString(), fontSize = 11.sp, color = palette.inkTertiary)
        }
    ) {
        val filters = ApplicantFilter.entries
        AppSegmented(
            options = filters.map { appString(it.labelRes()) },
            selectedIndex = filters.indexOf(state.filter),
            onSelect = { onFilter(filters[it]) }
        )

        if (state.isEmpty) {
            AppEmptyState(
                icon = R.drawable.ic_inbox,
                title = appString(R.string.co_app_empty_title),
                body = appString(R.string.co_app_empty_body)
            )
            AppButton(
                text = appString(R.string.co_app_empty_cta),
                onClick = { onOpenTab(CompanyTab.OPPORTUNITIES) },
                variant = AppButtonVariant.Secondary,
                fillMaxWidth = true
            )
            return@CompanyScreenFrame
        }

        CompanyCard {
            state.applicants.forEachIndexed { index, applicant ->
                AppListRow(
                    title = appString(R.string.co_app_row, applicant.number),
                    subtitle = "${applicant.opportunityTitle} · ${ageLabel(applicant.ageDays)}",
                    showDivider = index != state.applicants.lastIndex,
                    onClick = { onOpenApplicant(applicant.id) },
                    leading = {
                        AppAvatar(initial = ArabicDates.arabicDigits(applicant.number), size = 32.dp)
                    },
                    trailing = {
                        AppStatusPill(text = applicant.status.label(), tone = applicant.status.tone())
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_left),
                            contentDescription = null,
                            tint = palette.inkQuaternary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
        if (state.hasMore) {
            AppButton(
                text = appString(R.string.co_app_more),
                onClick = onLoadMore,
                enabled = !state.isLoadingMore,
                variant = AppButtonVariant.Secondary,
                fillMaxWidth = true
            )
        }
        CompanyHint(text = appString(R.string.co_app_hint))
    }
}

private fun ApplicantFilter.labelRes(): Int = when (this) {
    ApplicantFilter.ALL -> R.string.co_filter_all
    ApplicantFilter.NEW -> R.string.co_st_new
    ApplicantFilter.REVIEW -> R.string.co_st_review
    ApplicantFilter.INTERVIEW -> R.string.co_st_interview
}
