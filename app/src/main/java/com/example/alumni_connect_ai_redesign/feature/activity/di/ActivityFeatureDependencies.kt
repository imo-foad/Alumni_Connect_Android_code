package com.example.alumni_connect_ai_redesign.feature.activity.di

import com.example.alumni_connect_ai_redesign.domain.repository.ActivityRepository

/** اعتماديات حزمة نشاطي (١٤) — مستودع واحد. */
data class ActivityFeatureDependencies(
    val activityRepository: ActivityRepository
)
