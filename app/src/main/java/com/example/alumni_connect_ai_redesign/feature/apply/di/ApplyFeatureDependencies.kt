package com.example.alumni_connect_ai_redesign.feature.apply.di

import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository

/** اعتماديات حزمة التقديم (١٢) — مستودع واحد. */
data class ApplyFeatureDependencies(
    val applicationRepository: ApplicationRepository
)
