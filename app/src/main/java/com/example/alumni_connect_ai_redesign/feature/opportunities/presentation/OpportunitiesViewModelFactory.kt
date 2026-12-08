package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository

/** مصنع قائمة الفرص. */
class OpportunitiesViewModelFactory(
    private val opportunityRepository: OpportunityRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OpportunitiesViewModel::class.java)) {
            return OpportunitiesViewModel(opportunityRepository = opportunityRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
