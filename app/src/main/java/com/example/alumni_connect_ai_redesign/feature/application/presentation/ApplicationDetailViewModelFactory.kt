package com.example.alumni_connect_ai_redesign.feature.application.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository

/** مصنع ViewModel تفاصيل الطلب — بياخد المعرّف من المسار. */
class ApplicationDetailViewModelFactory(
    private val applicationRepository: ApplicationRepository,
    private val applicationId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ApplicationDetailViewModel::class.java)) {
            return ApplicationDetailViewModel(
                applicationRepository = applicationRepository,
                applicationId = applicationId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
