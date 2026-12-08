package com.example.alumni_connect_ai_redesign.feature.application.di

import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository

/** اعتماديات حزمة تفاصيل الطلب (١٣) — مستودع واحد. */
data class ApplicationFeatureDependencies(
    val applicationRepository: ApplicationRepository
)
