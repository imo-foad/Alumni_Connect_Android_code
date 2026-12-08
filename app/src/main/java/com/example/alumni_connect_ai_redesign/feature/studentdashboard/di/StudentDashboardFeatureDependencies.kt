package com.example.alumni_connect_ai_redesign.feature.studentdashboard.di

import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository

/** اعتماديات حزمة لوحة الطالب (الإطار ٣٧). */
data class StudentDashboardFeatureDependencies(
    val studentDashboardRepository: StudentDashboardRepository
)
