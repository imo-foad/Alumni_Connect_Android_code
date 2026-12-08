package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository

/** مصنع ViewModel سيري الذاتية. */
class CvFilesViewModelFactory(
    private val cvRepository: CvRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(CvFilesViewModel::class.java)) {
            return CvFilesViewModel(
                cvRepository = cvRepository,
                savedState = extras.createSavedStateHandle()
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
