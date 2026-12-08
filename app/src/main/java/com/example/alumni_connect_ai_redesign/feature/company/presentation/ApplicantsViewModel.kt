package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantSummary
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApplicantsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val filter: ApplicantFilter = ApplicantFilter.ALL,
    val applicants: List<ApplicantSummary> = emptyList(),
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
) {
    /** إطار ٤٩: مفيش متقدمين. */
    val isEmpty: Boolean get() = !isLoading && error == null && applicants.isEmpty()
}

/** متقدمو الشركة كلها (٤٨ و٤٩): فلتر بالحالة وصفحات. تغيير الفلتر بيلغي الطلب الجاري. */
class ApplicantsViewModel(
    private val applicantRepository: ApplicantRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(ApplicantsUiState())
    val state: StateFlow<ApplicantsUiState> = mutableState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun load() {
        loadJob?.cancel()
        val filter = mutableState.value.filter
        mutableState.update { it.copy(isLoading = true, error = null, isLoadingMore = false) }
        loadJob = viewModelScope.launch {
            when (val result = applicantRepository.loadApplicants(filter, PageRequest.First)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        applicants = result.value.items,
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, applicants = emptyList(), error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onFilterChange(filter: ApplicantFilter) {
        if (filter == mutableState.value.filter) return
        mutableState.update { it.copy(filter = filter) }
        load()
    }

    fun loadMore() {
        val current = mutableState.value
        val cursor = current.nextCursor
        if (!current.hasMore || cursor == null || current.isLoadingMore || current.isLoading) return

        mutableState.update { it.copy(isLoadingMore = true) }
        loadJob = viewModelScope.launch {
            when (val result = applicantRepository.loadApplicants(current.filter, PageRequest(cursor = cursor))) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoadingMore = false,
                        applicants = it.applicants + result.value.items,
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor
                    )
                }

                is AppResult.Failure -> mutableState.update { it.copy(isLoadingMore = false) }
            }
        }
    }
}
