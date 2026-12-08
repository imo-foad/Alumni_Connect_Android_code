package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobStatus
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository

sealed interface AdminPlatformJobsEvent {
    data object Closed : AdminPlatformJobsEvent
    data class Failed(val error: AppError) : AdminPlatformJobsEvent
}

data class AdminPlatformJobsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val jobs: List<PlatformJob> = emptyList(),
    val selectedId: String? = null,
    val isClosing: Boolean = false
) {
    val selected: PlatformJob? get() = jobs.firstOrNull { it.id == selectedId }

    /** "تعديل المسودة" للمسودة بس. */
    val canEdit: Boolean get() = selected?.status == PlatformJobStatus.DRAFT && !isClosing

    /** "إغلاق المنشورة" للمنشورة بس. */
    val canClose: Boolean get() = selected?.status == PlatformJobStatus.PUBLISHED && !isClosing
}

/** وظائف المنصة (٥٥): اختيار وظيفة وبعدين تعديل مسودة أو إغلاق منشورة. الإنشاء والتعديل في نموذج لوحده. */
class AdminPlatformJobsViewModel(
    private val repository: AdminPlatformJobRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(AdminPlatformJobsUiState())
    val state: StateFlow<AdminPlatformJobsUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<AdminPlatformJobsEvent>(Channel.BUFFERED)
    val events: Flow<AdminPlatformJobsEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadJobs()) {
                is AppResult.Success -> mutableState.update { it.copy(isLoading = false, jobs = result.value) }
                is AppResult.Failure -> mutableState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun retry() = load()

    fun select(jobId: String) {
        mutableState.update { it.copy(selectedId = if (it.selectedId == jobId) null else jobId) }
    }

    fun closeSelected() {
        val current = mutableState.value
        val job = current.selected ?: return
        if (!current.canClose) return

        mutableState.update { it.copy(isClosing = true) }
        viewModelScope.launch {
            when (val result = repository.close(job.id)) {
                is AppResult.Success -> {
                    mutableState.update { it.copy(isClosing = false, jobs = result.value) }
                    eventChannel.send(AdminPlatformJobsEvent.Closed)
                }
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isClosing = false) }
                    eventChannel.send(AdminPlatformJobsEvent.Failed(result.error))
                }
            }
        }
    }
}
