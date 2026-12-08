package com.example.alumni_connect_ai_redesign.feature.insights.di

import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository

/** اعتماديات حزمة الرؤى المهنية (٢٠). */
data class InsightsFeatureDependencies(
    val insightRepository: InsightRepository
)
