package com.example.alumni_connect_ai_redesign.feature.opportunities.di

import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository

/** اعتماديات حزمة الفرص (القائمة + التفاصيل) — مستودع واحد. */
data class OpportunitiesFeatureDependencies(
    val opportunityRepository: OpportunityRepository
)
