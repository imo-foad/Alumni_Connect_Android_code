package com.example.alumni_connect_ai_redesign.feature.academic.di

import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository

/** اعتماديات حزمة المعلومات الأكاديمية (الإطار ٣٤). */
data class AcademicFeatureDependencies(
    val academicRepository: AcademicRepository
)
