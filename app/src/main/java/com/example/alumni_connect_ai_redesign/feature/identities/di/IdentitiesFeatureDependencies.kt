package com.example.alumni_connect_ai_redesign.feature.identities.di

import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository

/** اعتماديات شاشة الهويات — مستودع واحد. */
data class IdentitiesFeatureDependencies(
    val identityRepository: IdentityRepository
)
