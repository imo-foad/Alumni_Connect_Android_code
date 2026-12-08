package com.example.alumni_connect_ai_redesign.feature.faculty.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository

/** مصنع ViewModel مشاريع التخرج. */
class FacultyProjectsViewModelFactory(
    private val facultyRepository: FacultyRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FacultyProjectsViewModel::class.java)) {
            return FacultyProjectsViewModel(facultyRepository = facultyRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
