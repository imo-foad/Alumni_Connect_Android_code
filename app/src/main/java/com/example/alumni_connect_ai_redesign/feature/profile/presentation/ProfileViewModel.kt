package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard
import com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository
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
    val profile: GraduateProfile? = null,
    /** هوية طالب: مفيش ملف خريج، فبنعرض ملخص الطالب والأقسام المقفولة بدل خطأ. */
    val studentSummary: StudentProfileSummary? = null,
    /** أرقام لوحة الطالب (اختيارية). */
    val studentDashboard: StudentDashboard? = null
) {
    val isEmpty: Boolean get() = !isLoading && error == null && profile == null && studentSummary == null
}

/** ViewModel الملف الشخصي — قراءة بس، مفيش أوامر كتابة هنا. */
class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val studentDashboardRepository: StudentDashboardRepository? = null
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
                    it.copy(isLoading = false, profile = result.value, studentSummary = null, error = null)
                }

                is AppResult.Failure -> {
                    val failure = result.error
                    if (failure is AppError.Forbidden && failure.code == GRADUATE_REQUIRED_CODE) {
                        // طالب: مفيش صف خريج. مش خطأ، بنحمّل ملخص الطالب ونقفل الأقسام المهنية.
                        when (val summary = profileRepository.loadStudentSummary()) {
                            is AppResult.Success -> {
                                // أرقام اللوحة اختيارية: لو فشلت بنعرض الملخص من غيرها (مش خطأ).
                                val dashboard = when (val d = studentDashboardRepository?.loadDashboard()) {
                                    is AppResult.Success -> d.value
                                    else -> null
                                }
                                mutableState.update {
                                    it.copy(
                                        isLoading = false,
                                        profile = null,
                                        studentSummary = summary.value,
                                        studentDashboard = dashboard,
                                        error = null
                                    )
                                }
                            }

                            is AppResult.Failure -> mutableState.update {
                                it.copy(isLoading = false, studentSummary = null, error = summary.error)
                            }
                        }
                    } else {
                        mutableState.update {
                            it.copy(isLoading = false, studentSummary = null, error = failure)
                        }
                    }
                }
            }
        }
    }

    fun retry() = load()

    private companion object {
        const val GRADUATE_REQUIRED_CODE = "GRADUATE_PROFILE_REQUIRED"
    }
}
