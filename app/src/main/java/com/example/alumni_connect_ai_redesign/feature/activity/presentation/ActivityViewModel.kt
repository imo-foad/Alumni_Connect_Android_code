package com.example.alumni_connect_ai_redesign.feature.activity.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ActivityFeed
import com.example.alumni_connect_ai_redesign.domain.model.ActivityList
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecord
import com.example.alumni_connect_ai_redesign.domain.repository.ActivityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة شاشة نشاطي (١٤). */
data class ActivityUiState(
    val isLoading: Boolean = true,
    val feed: ActivityFeed = ActivityFeed(),
    val selectedList: ActivityList = ActivityList.APPLICATIONS,
    val error: AppError? = null
) {
    /** سطور التبويب المفتوح. */
    val visible: List<ActivityRecord> get() = feed.forList(selectedList)

    val isEmpty: Boolean get() = !isLoading && error == null && visible.isEmpty()

    fun countOf(list: ActivityList): Int = feed.forList(list).size
}

/**
 * ViewModel نشاطي.
 *
 * تحميل واحد بيجيب التلات قوائم، والتبويب بيغيّر العرض من غير ما يعيد
 * التحميل.
 */
class ActivityViewModel(
    private val activityRepository: ActivityRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(ActivityUiState())
    val state: StateFlow<ActivityUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = activityRepository.loadFeed()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, feed = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onListSelected(list: ActivityList) {
        mutableState.update { it.copy(selectedList = list) }
    }
}
