package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** تنبيه لمرة واحدة بيتعرض كـ Toast. */
enum class FacultyProjectsNotice { APPROVED }

/**
 * حالة مشاريع التخرج (شاشة مش في التصميم).
 *
 * [confirmProjectId] هو المشروع اللي اتطلب اعتماد إنجازه، و[approvingId]
 * بيمنع تكرار الأمر وهو شغّال.
 */
data class FacultyProjectsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val projects: List<FacultyProject> = emptyList(),
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val approvingId: String? = null,
    val confirmProjectId: String? = null,
    val notice: FacultyProjectsNotice? = null
) {
    val isEmpty: Boolean
        get() = !isLoading && error == null && projects.isEmpty()

    val confirmProject: FacultyProject?
        get() = projects.firstOrNull { it.id == confirmProjectId }
}

/** ViewModel المشاريع — قراءة بصفحات وأمر اعتماد واحد. */
class FacultyProjectsViewModel(
    private val facultyRepository: FacultyRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(FacultyProjectsUiState())
    val state: StateFlow<FacultyProjectsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = facultyRepository.loadProjects(PageRequest.First)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        projects = result.value.items,
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor,
                        error = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, projects = emptyList(), error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun loadMore() {
        val current = mutableState.value
        val cursor = current.nextCursor
        if (!current.hasMore || cursor == null || current.isLoadingMore) return

        mutableState.update { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            when (val result = facultyRepository.loadProjects(PageRequest(cursor = cursor))) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoadingMore = false,
                        projects = it.projects + result.value.items,
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor
                    )
                }

                is AppResult.Failure -> mutableState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    /** فتح حوار تأكيد الاعتماد. */
    fun requestApprove(projectId: String) {
        mutableState.update { it.copy(confirmProjectId = projectId) }
    }

    fun dismissConfirm() {
        mutableState.update { it.copy(confirmProjectId = null) }
    }

    /** اعتماد إنجاز المشروع — المستودع بيرجّع القائمة كلها، فبنستبدلها. */
    fun confirmApprove() {
        val current = mutableState.value
        val projectId = current.confirmProjectId ?: return
        if (current.approvingId != null) return

        mutableState.update { it.copy(approvingId = projectId, confirmProjectId = null) }

        viewModelScope.launch {
            when (val result = facultyRepository.approveProject(projectId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        approvingId = null,
                        projects = result.value,
                        notice = FacultyProjectsNotice.APPROVED
                    )
                }

                is AppResult.Failure -> mutableState.update { it.copy(approvingId = null) }
            }
        }
    }

    fun onNoticeShown() {
        mutableState.update { it.copy(notice = null) }
    }
}
