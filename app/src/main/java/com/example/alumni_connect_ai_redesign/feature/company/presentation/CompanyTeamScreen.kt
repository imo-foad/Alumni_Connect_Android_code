package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppListRow
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSegmented
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.component.CompanyTab
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CompanyTeam
import com.example.alumni_connect_ai_redesign.domain.model.MemberFieldError
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft

/**
 * فريق الشركة. المالك (٤٣) بيشوف نموذج الإضافة بالمعرّف، وأي دور تاني (٤٤)
 * بيشوف لافتة القفل وأدوات معطّلة.
 */
@Composable
fun CompanyTeamScreenRoute(
    viewModel: CompanyTeamViewModel,
    onBack: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyEvents(viewModel.events) { event, toast ->
        when (event) {
            CompanyTeamEvent.MemberAdded -> toast(R.string.co_team_added)
            is CompanyTeamEvent.Failed -> toast(event.error.messageRes())
        }
    }
    CompanyTeamScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenTab = onOpenTab,
        onUserId = viewModel::onUserIdChange,
        onRole = viewModel::onRoleChange,
        onClear = viewModel::clearDraft,
        onAdd = viewModel::addMember
    )
}

@Composable
fun CompanyTeamScreen(
    state: CompanyTeamUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenTab: (CompanyTab) -> Unit,
    onUserId: (String) -> Unit,
    onRole: (com.example.alumni_connect_ai_redesign.domain.model.CompanyRole) -> Unit,
    onClear: () -> Unit,
    onAdd: () -> Unit
) {
    val canManage = state.team?.canManage == true
    CompanyScreenFrame(
        title = appString(R.string.co_team_title),
        onBack = onBack,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = onRetry,
        activeTab = CompanyTab.TEAM,
        onSelectTab = onOpenTab,
        topTrailing = if (canManage) {
            {
                val palette = LocalAppPalette.current
                Text(
                    text = appString(R.string.co_team_add),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.isAdding) palette.inkQuaternary else palette.primary,
                    modifier = Modifier.clickable(enabled = !state.isAdding, onClick = onAdd)
                )
            }
        } else {
            null
        }
    ) {
        val team = state.team ?: return@CompanyScreenFrame
        if (!team.canManage) {
            AppBanner(
                text = appString(R.string.co_team_readonly, team.myRole.name),
                icon = R.drawable.ic_lock
            )
        }
        MemberList(team)
        if (team.canManage) {
            ManageTools(state, onUserId, onRole, onClear, onAdd)
        } else {
            DisabledTools()
        }
    }
}

@Composable
private fun MemberList(team: CompanyTeam) {
    CompanyCard {
        team.members.forEachIndexed { index, member ->
            AppListRow(
                title = member.name,
                subtitle = member.email,
                showDivider = index != team.members.lastIndex,
                leading = { AppAvatar(initial = member.initial, size = 36.dp) },
                trailing = { AppStatusPill(text = member.role.name, tone = member.role.tone()) }
            )
        }
    }
}

@Composable
private fun ManageTools(
    state: CompanyTeamUiState,
    onUserId: (String) -> Unit,
    onRole: (com.example.alumni_connect_ai_redesign.domain.model.CompanyRole) -> Unit,
    onClear: () -> Unit,
    onAdd: () -> Unit
) {
    CompanyHint(text = appString(R.string.co_team_owner_hint))

    AppSectionLabel(text = appString(R.string.co_team_role_section), topPadding = 6.dp)
    val roles = NewMemberDraft.AssignableRoles
    AppSegmented(
        options = roles.map { it.name },
        selectedIndex = roles.indexOf(state.draft.role).coerceAtLeast(0),
        onSelect = { onRole(roles[it]) },
        enabled = !state.isAdding
    )

    val idError = when {
        MemberFieldError.USER_ID_REQUIRED in state.fieldErrors -> appString(R.string.co_err_member_id)
        MemberFieldError.USER_ID_INVALID in state.fieldErrors -> appString(R.string.co_err_member_uuid)
        MemberFieldError.ROLE_NOT_ASSIGNABLE in state.fieldErrors -> appString(R.string.co_err_member_role)
        else -> null
    }
    AppTextField(
        value = state.draft.userId,
        onValueChange = onUserId,
        label = appString(R.string.co_team_member_id),
        optionalLabel = appString(R.string.co_team_uuid_tag),
        placeholder = "123e4567-e89b-42d3-a456-426614174000",
        placeholderFontFamily = FontFamily.Monospace,
        errorMessage = idError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        textAlign = TextAlign.Left,
        enabled = !state.isAdding,
        leadingIcon = {
            androidx.compose.material3.Icon(
                painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_id),
                contentDescription = null,
                tint = LocalAppPalette.current.inkQuaternary,
                modifier = Modifier.size(16.dp)
            )
        }
    )
    CompanyHint(text = appString(R.string.co_team_id_hint))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        AppButton(
            text = appString(R.string.co_cancel),
            onClick = onClear,
            variant = AppButtonVariant.Secondary,
            enabled = !state.isAdding,
            modifier = Modifier.weight(1f)
        )
        AppButton(
            text = appString(R.string.co_team_add_member),
            onClick = onAdd,
            enabled = !state.isAdding,
            modifier = Modifier.weight(1.6f)
        )
    }
}

/** إطار ٤٤: حقل المعرّف وزرّا "تعديل" و"سحب من الفريق" معطّلين لغير المالك. */
@Composable
private fun DisabledTools() {
    AppSectionLabel(text = appString(R.string.co_team_disabled_tools), topPadding = 6.dp)
    AppTextField(
        value = "",
        onValueChange = {},
        label = appString(R.string.co_team_member_id_uuid),
        placeholder = "123e4567-e89b-42d3-a456-426614174000",
        placeholderFontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Left,
        enabled = false
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        AppButton(
            text = appString(R.string.co_team_edit),
            onClick = {},
            enabled = false,
            variant = AppButtonVariant.Secondary,
            modifier = Modifier.weight(1f)
        )
        AppButton(
            text = appString(R.string.co_team_remove),
            onClick = {},
            enabled = false,
            variant = AppButtonVariant.Secondary,
            modifier = Modifier.weight(1f)
        )
    }
}
