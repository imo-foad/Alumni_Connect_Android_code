package com.example.alumni_connect_ai_redesign.feature.insights.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository

/** مصنع ViewModel الرؤى المهنية. */
class InsightsViewModelFactory(
    private val insightRepository: InsightRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InsightsViewModel::class.java)) {
            return InsightsViewModel(insightRepository = insightRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
