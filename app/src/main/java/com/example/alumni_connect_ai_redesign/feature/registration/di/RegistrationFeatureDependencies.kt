package com.example.alumni_connect_ai_redesign.feature.registration.di

import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository

/** اعتماديات حزمة تسجيلي (١٧ و١٨) — نفس مستودع البرامج. */
data class RegistrationFeatureDependencies(
    val programRepository: ProgramRepository
)
