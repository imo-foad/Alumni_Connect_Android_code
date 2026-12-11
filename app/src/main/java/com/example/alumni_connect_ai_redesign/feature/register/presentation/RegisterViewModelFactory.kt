package com.example.alumni_connect_ai_redesign.feature.register.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository

/** مصنع يدوي للـ ViewModel — نفس نمط بقية الحزم، من غير Hilt. */
class RegisterViewModelFactory(
    private val authRepository: AuthRepository,
    private val pendingRegistrationStore: PendingRegistrationStore
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RegisterViewModel::class.java)) {
            return RegisterViewModel(
                authRepository = authRepository,
                pendingRegistrationStore = pendingRegistrationStore
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
