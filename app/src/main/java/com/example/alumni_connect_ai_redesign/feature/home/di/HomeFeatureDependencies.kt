package com.example.alumni_connect_ai_redesign.feature.home.di

import com.example.alumni_connect_ai_redesign.domain.repository.HomeRepository

/** اعتماديات لوحة الخريج (شاشة ٠٧) — مستودع واحد. */
data class HomeFeatureDependencies(
    val homeRepository: HomeRepository
)
