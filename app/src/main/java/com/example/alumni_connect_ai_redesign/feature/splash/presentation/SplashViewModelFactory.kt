package com.example.alumni_connect_ai_redesign.feature.splash.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/**
 * مصنع يدوي للـ ViewModel — نفس نمط بقية الحزم، من غير Hilt.
 *
 * لما الحزمة تحتاج اعتماديات أكتر، بتتضاف هنا بس.
 */
class SplashViewModelFactory(
    private val sessionRepository: SessionRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(SplashViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: " + modelClass.name)
        }
        @Suppress("UNCHECKED_CAST")
        return SplashViewModel(sessionRepository) as T
    }
}
