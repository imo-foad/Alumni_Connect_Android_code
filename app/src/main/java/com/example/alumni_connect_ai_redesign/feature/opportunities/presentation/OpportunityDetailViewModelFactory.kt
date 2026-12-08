package com.example.alumni_connect_ai_redesign.feature.opportunities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository

/** مصنع تفاصيل الفرصة — بياخد المعرّف من المسار. */
class OpportunityDetailViewModelFactory(
    private val opportunityRepository: OpportunityRepository,
    private val opportunityId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OpportunityDetailViewModel::class.java)) {
            return OpportunityDetailViewModel(
                opportunityRepository = opportunityRepository,
                opportunityId = opportunityId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
