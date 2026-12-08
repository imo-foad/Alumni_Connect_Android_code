package com.example.alumni_connect_ai_redesign.feature.cv.di

import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository

/** اعتماديات حزمة السيرة الذاتية (٢١ و٢٢). */
data class CvFeatureDependencies(
    val cvRepository: CvRepository
)
