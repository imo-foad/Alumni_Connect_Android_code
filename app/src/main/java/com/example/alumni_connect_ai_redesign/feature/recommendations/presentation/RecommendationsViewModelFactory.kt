package com.example.alumni_connect_ai_redesign.feature.recommendations.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository

/** مصنع ViewModel التوصيات. */
class RecommendationsViewModelFactory(
    private val recommendationRepository: RecommendationRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RecommendationsViewModel::class.java)) {
            return RecommendationsViewModel(
                recommendationRepository = recommendationRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
