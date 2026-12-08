package com.example.alumni_connect_ai_redesign.feature.academic.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository

/** مصنع ViewModel المعلومات الأكاديمية. */
class AcademicViewModelFactory(
    private val academicRepository: AcademicRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AcademicViewModel::class.java)) {
            return AcademicViewModel(academicRepository = academicRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
