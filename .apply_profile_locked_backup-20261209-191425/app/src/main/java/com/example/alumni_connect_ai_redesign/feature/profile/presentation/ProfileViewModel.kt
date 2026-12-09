package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة الملف الشخصي (٢٨ و٢٩).
 *
 * [profile] هي كل حاجة الشاشة بترسمها: الاسم والحرف والتخصص وسنة التخرج
 * وشارة التوثيق وحالة الصورة وعدد السير ومعاينة المهارات.
 */
data class ProfileUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val profile: GraduateProfile? = null
) {
    val isEmpty: Boolean get() = !isLoading && error == null && profile == null
}

/** ViewModel الملف الشخصي — قراءة بس، مفيش أوامر كتابة هنا. */
class ProfileViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = mutableState.asStateFlow()

    // مفيش تحميل في init: الشاشة هي اللي بتطلب التحميل لما تتركّب، عشان
    // الرجوع لملفي بعد تعديل المهارات أو السيرة يحدّث الرأس (المعاينة والعدد).

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = profileRepository.loadProfile()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, profile = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()
}
