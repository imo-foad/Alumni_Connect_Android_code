package com.example.alumni_connect_ai_redesign.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/** مصنع يدوي للـ ViewModel — نفس نمط بقية الحزم، من غير Hilt. */
class LoginViewModelFactory(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: " + modelClass.name)
        }
        @Suppress("UNCHECKED_CAST")
        return LoginViewModel(authRepository, sessionRepository) as T
    }
}
