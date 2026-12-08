package com.example.alumni_connect_ai_redesign.feature.apply.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository

/** مصنع ViewModel التقديم — بياخد معرّف الفرصة من المسار. */
class ApplyViewModelFactory(
    private val applicationRepository: ApplicationRepository,
    private val opportunityId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(ApplyViewModel::class.java)) {
            return ApplyViewModel(
                applicationRepository = applicationRepository,
                opportunityId = opportunityId,
                savedState = extras.createSavedStateHandle()
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
