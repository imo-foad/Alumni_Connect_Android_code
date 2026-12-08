package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityFilter
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind

/** فرص الشركة (٤٥). نشر وإغلاق بدون حوار تأكيد؛ التدريب الداخلي للعرض فقط. */
@Composable
fun CompanyOpportunitiesScreenRoute(
    viewModel: CompanyOpportunitiesViewModel,
    onBack: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onCreate: () -> Unit,
    onOpen: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyEvents(viewModel.events) { event, toast ->
        when (event) {
            CompanyOpportunitiesEvent.Published -> toast(R.string.co_opp_published_toast)
            CompanyOpportunitiesEvent.Closed -> toast(R.string.co_opp_closed_toast)
            is CompanyOpportunitiesEvent.Failed -> toast(event.error.messageRes())
        }
    }
    CompanyOpportunitiesScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenTab = onOpenTab,
        onCreate = onCreate,
        onOpen = onOpen,
        onFilter = viewModel::onFilterChange,
        onPublish = viewModel::publish,
        onClose = viewModel::close
    )
}

@Composable
fun CompanyOpportunitiesScreen(
    state: CompanyOpportunitiesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onCreate: () -> Unit,
    onOpen: (String) -> Unit,
    onFilter: (OpportunityFilter) -> Unit,
    onPublish: (String) -> Unit,
    onClose: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val canCreate = state.access?.role?.canCreateOpportunities == true
    CompanyScreenFrame(
        title = appString(R.string.co_opps_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        activeTab = CompanyTab.OPPORTUNITIES,
        onSelectTab = onOpenTab,
        topTrailing = if (canCreate) {
            {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCreate),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = appString(R.string.co_opps_add),
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            null
        }
    ) {
        val filters = OpportunityFilter.entries
        AppSegmented(
            options = filters.map { appString(it.labelRes()) },
            selectedIndex = filters.indexOf(state.filter),
            onSelect = { onFilter(filters[it]) }
        )

        val visible = state.visible
        if (visible.isEmpty()) {
            AppEmptyState(
                icon = R.drawable.ic_brief,
                title = appString(R.string.co_opps_empty_title),
                body = appString(R.string.co_opps_empty_body)
            )
        }
        visible.forEach { item ->
            OpportunityCard(
                item = item,
                busy = item.id in state.busyIds,
                canPublish = state.canPublish(item),
                canClose = state.canClose(item),
                canEdit = state.canEdit(item),
                onOpen = onOpen,
                onPublish = onPublish,
                onClose = onClose
            )
        }
        if (state.access?.role?.canEditOpportunities == true) {
            CompanyHint(text = appString(R.string.co_opps_owner_hint))
        }
    }
}

private fun OpportunityFilter.labelRes(): Int = when (this) {
    OpportunityFilter.ALL -> R.string.co_filter_all
    OpportunityFilter.DRAFT -> R.string.co_filter_draft
    OpportunityFilter.PUBLISHED -> R.string.co_filter_published
    OpportunityFilter.CLOSED -> R.string.co_filter_closed
}

@Composable
private fun OpportunityCard(
    item: CompanyOpportunity,
    busy: Boolean,
    canPublish: Boolean,
    canClose: Boolean,
    canEdit: Boolean,
    onOpen: (String) -> Unit,
    onPublish: (String) -> Unit,
    onClose: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val kind = appString(
        if (item.kind == OpportunityKind.INTERNSHIP) R.string.opp_kind_internship else R.string.opp_kind_job
    )
    val middle = if (item.status == CompanyOpportunityStatus.DRAFT) {
        appString(R.string.co_opp_draft_unpublished)
    } else {
        appString(R.string.co_opp_applicants, item.applicantCount)
    }
    val deadline = item.deadlineEpochMillis?.let {
        appString(R.string.co_opp_deadline, ArabicDates.latinDayArabicMonth(it))
    }
    val subtitle = listOfNotNull(kind, middle, deadline).joinToString(" · ")

    CompanyCard {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
                    Text(text = subtitle, fontSize = 11.sp, color = palette.inkTertiary)
                }
                AppStatusPill(text = item.status.label(), tone = item.status.tone())
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (canPublish) {
                    AppButton(
                        text = appString(R.string.co_opp_publish),
                        onClick = { onPublish(item.id) },
                        enabled = !busy,
                        size = AppButtonSize.Small,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (canClose) {
                    AppButton(
                        text = appString(R.string.co_opp_close),
                        onClick = { onClose(item.id) },
                        enabled = !busy,
                        variant = AppButtonVariant.Secondary,
                        size = AppButtonSize.Small,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (canEdit) {
                    AppButton(
                        text = appString(R.string.co_opp_edit),
                        onClick = { onOpen(item.id) },
                        enabled = !busy,
                        variant = AppButtonVariant.Secondary,
                        size = AppButtonSize.Small,
                        modifier = Modifier.weight(1f)
                    )
                } else if (!canPublish && !canClose) {
                    AppButton(
                        text = appString(R.string.co_opp_details),
                        onClick = { onOpen(item.id) },
                        variant = AppButtonVariant.Secondary,
                        size = AppButtonSize.Small,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (item.kind == OpportunityKind.INTERNSHIP) {
                Spacer(modifier = Modifier.height(8.dp))
                CompanyHint(text = appString(R.string.co_opp_internship_hint))
            }
        }
    }
}
