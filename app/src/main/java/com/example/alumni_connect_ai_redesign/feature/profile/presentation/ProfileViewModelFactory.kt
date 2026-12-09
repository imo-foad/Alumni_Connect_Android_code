package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository

/** مصنع بسيط بدل DI كامل — نفس نمط باقي الحزم. */
class ProfileViewModelFactory(
    private val profileRepository: ProfileRepository,
    private val studentDashboardRepository: StudentDashboardRepository? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ProfileViewModel(
            profileRepository = profileRepository,
            studentDashboardRepository = studentDashboardRepository
        ) as T
    }
}
