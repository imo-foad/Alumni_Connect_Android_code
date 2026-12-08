package com.example.alumni_connect_ai_redesign.feature.recommendations.di

import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository

/** اعتماديات حزمة التوصيات (١٩). */
data class RecommendationsFeatureDependencies(
    val recommendationRepository: RecommendationRepository
)
