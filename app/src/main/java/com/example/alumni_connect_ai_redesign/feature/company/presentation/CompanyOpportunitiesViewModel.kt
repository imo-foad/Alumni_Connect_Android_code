package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityFilter
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityRules
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CompanyOpportunitiesEvent {
    data object Published : CompanyOpportunitiesEvent
    data object Closed : CompanyOpportunitiesEvent
    data class Failed(val error: AppError) : CompanyOpportunitiesEvent
}

data class CompanyOpportunitiesUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val items: List<CompanyOpportunity> = emptyList(),
    val access: CompanyAccess? = null,
    val filter: OpportunityFilter = OpportunityFilter.ALL,
    val busyIds: Set<String> = emptySet()
) {
    val visible: List<CompanyOpportunity>
        get() = items.filter { filter.matches(it.status) }

    fun canPublish(item: CompanyOpportunity): Boolean =
        access != null && OpportunityRules.canPublish(item, access)

    fun canClose(item: CompanyOpportunity): Boolean =
        access != null && OpportunityRules.canClose(item, access)

    fun canEdit(item: CompanyOpportunity): Boolean =
        access != null && OpportunityRules.canEdit(item, access)
}

/**
 * قائمة فرص الشركة (٤٥). النشر والإغلاق بدون حوار تأكيد (التصميم ما بيرسمش حوارًا)،
 * وكل فرصة ليها حالة انشغال خاصة بيها ([CompanyOpportunitiesUiState.busyIds]).
 */
class CompanyOpportunitiesViewModel(
    private val opportunityRepository: CompanyOpportunityRepository,
    private val accessRepository: CompanyAccessRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(CompanyOpportunitiesUiState())
    val state: StateFlow<CompanyOpportunitiesUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<CompanyOpportunitiesEvent>(Channel.BUFFERED)
    val events: Flow<CompanyOpportunitiesEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val access = accessRepository.loadAccess()
            if (access is AppResult.Failure) {
                mutableState.update { it.copy(isLoading = false, error = access.error) }
                return@launch
            }
            when (val result = opportunityRepository.loadOpportunities()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        items = result.value,
                        access = (access as AppResult.Success).value
                    )
                }

                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()

    fun onFilterChange(filter: OpportunityFilter) {
        mutableState.update { it.copy(filter = filter) }
    }

    fun publish(opportunityId: String) {
        val item = mutableState.value.items.firstOrNull { it.id == opportunityId } ?: return
        if (!mutableState.value.canPublish(item)) return
        runCommand(opportunityId, CompanyOpportunitiesEvent.Published) {
            opportunityRepository.publishOpportunity(opportunityId)
        }
    }

    fun close(opportunityId: String) {
        val item = mutableState.value.items.firstOrNull { it.id == opportunityId } ?: return
        if (!mutableState.value.canClose(item)) return
        runCommand(opportunityId, CompanyOpportunitiesEvent.Closed) {
            opportunityRepository.closeOpportunity(opportunityId)
        }
    }

    private fun runCommand(
        opportunityId: String,
        success: CompanyOpportunitiesEvent,
        command: suspend () -> AppResult<CompanyOpportunity>
    ) {
        if (opportunityId in mutableState.value.busyIds) return
        mutableState.update { it.copy(busyIds = it.busyIds + opportunityId) }
        viewModelScope.launch {
            when (val result = command()) {
                is AppResult.Success -> {
                    mutableState.update { state ->
                        state.copy(
                            busyIds = state.busyIds - opportunityId,
                            items = state.items.map { if (it.id == opportunityId) result.value else it }
                        )
                    }
                    eventChannel.send(success)
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(busyIds = it.busyIds - opportunityId) }
                    eventChannel.send(CompanyOpportunitiesEvent.Failed(result.error))
                }
            }
        }
    }
}
