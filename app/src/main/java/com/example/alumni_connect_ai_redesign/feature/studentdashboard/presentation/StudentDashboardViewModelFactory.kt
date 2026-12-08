package com.example.alumni_connect_ai_redesign.feature.studentdashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository

/** مصنع ViewModel لوحة الطالب. */
class StudentDashboardViewModelFactory(
    private val studentDashboardRepository: StudentDashboardRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudentDashboardViewModel::class.java)) {
            return StudentDashboardViewModel(
                studentDashboardRepository = studentDashboardRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
