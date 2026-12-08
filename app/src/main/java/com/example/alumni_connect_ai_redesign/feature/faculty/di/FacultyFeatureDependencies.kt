package com.example.alumni_connect_ai_redesign.feature.faculty.di

import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository

/** اعتماديات حزمة هيئة التدريس (الإطار ٣٨ + السجل الأكاديمي والمشاريع). */
data class FacultyFeatureDependencies(
    val facultyRepository: FacultyRepository
)
