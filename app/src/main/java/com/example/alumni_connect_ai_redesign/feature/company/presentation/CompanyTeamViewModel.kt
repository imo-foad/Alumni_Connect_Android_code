package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyTeam
import com.example.alumni_connect_ai_redesign.domain.model.MemberFieldError
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyTeamRepository
import com.example.alumni_connect_ai_redesign.feature.company.domain.MemberValidation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CompanyTeamEvent {
    data object MemberAdded : CompanyTeamEvent
    data class Failed(val error: AppError) : CompanyTeamEvent
}

data class CompanyTeamUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val team: CompanyTeam? = null,
    val draft: NewMemberDraft = NewMemberDraft(),
    val fieldErrors: Set<MemberFieldError> = emptySet(),
    val isAdding: Boolean = false
)

/**
 * فريق الشركة (٤٣ و٤٤). الإضافة للمالك فقط (من [CompanyTeam.canManage] اللي جاية
 * من السيرفر)، والمعرّف في [SavedStateHandle]، والإضافة بتتمنع وهي شغّالة.
 */
class CompanyTeamViewModel(
    private val teamRepository: CompanyTeamRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(CompanyTeamUiState(draft = restoreDraft()))
    val state: StateFlow<CompanyTeamUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<CompanyTeamEvent>(Channel.BUFFERED)
    val events: Flow<CompanyTeamEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = teamRepository.loadTeam()) {
                is AppResult.Success -> mutableState.update { it.copy(isLoading = false, team = result.value) }
                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, team = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onUserIdChange(value: String) {
        savedState[KEY_USER_ID] = value
        mutableState.update { it.copy(draft = it.draft.copy(userId = value), fieldErrors = emptySet()) }
    }

    fun onRoleChange(role: CompanyRole) {
        savedState[KEY_ROLE] = role.name
        mutableState.update { it.copy(draft = it.draft.copy(role = role), fieldErrors = emptySet()) }
    }

    /** زر "إلغاء" في نموذج الإضافة: بيمسح المسودة. */
    fun clearDraft() {
        savedState.remove<String>(KEY_USER_ID)
        savedState.remove<String>(KEY_ROLE)
        mutableState.update { it.copy(draft = NewMemberDraft(), fieldErrors = emptySet()) }
    }

    fun addMember() {
        val current = mutableState.value
        val team = current.team ?: return
        if (!team.canManage || current.isAdding) return

        val errors = MemberValidation.validate(current.draft)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(fieldErrors = errors) }
            return
        }

        mutableState.update { it.copy(isAdding = true, fieldErrors = emptySet()) }
        viewModelScope.launch {
            when (val result = teamRepository.addMember(current.draft)) {
                is AppResult.Success -> {
                    savedState.remove<String>(KEY_USER_ID)
                    mutableState.update {
                        it.copy(isAdding = false, team = result.value, draft = NewMemberDraft(role = it.draft.role))
                    }
                    eventChannel.send(CompanyTeamEvent.MemberAdded)
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isAdding = false) }
                    eventChannel.send(CompanyTeamEvent.Failed(result.error))
                }
            }
        }
    }

    private fun restoreDraft(): NewMemberDraft = NewMemberDraft(
        userId = savedState.get<String>(KEY_USER_ID).orEmpty(),
        role = savedState.get<String>(KEY_ROLE)
            ?.let { name -> NewMemberDraft.AssignableRoles.firstOrNull { it.name == name } }
            ?: CompanyRole.RECRUITER
    )

    private companion object {
        const val KEY_USER_ID = "member_user_id"
        const val KEY_ROLE = "member_role"
    }
}
