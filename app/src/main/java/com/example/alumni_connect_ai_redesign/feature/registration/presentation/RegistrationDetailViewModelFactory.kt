package com.example.alumni_connect_ai_redesign.feature.registration.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository

/** مصنع ViewModel تسجيلي — بياخد معرّف التسجيل من المسار. */
class RegistrationDetailViewModelFactory(
    private val programRepository: ProgramRepository,
    private val registrationId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RegistrationDetailViewModel::class.java)) {
            return RegistrationDetailViewModel(
                programRepository = programRepository,
                registrationId = registrationId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
