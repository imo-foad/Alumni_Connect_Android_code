package com.example.alumni_connect_ai_redesign.feature.program.di

import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository

/** اعتماديات حزمة تفاصيل البرنامج (١٥ و١٦) — مستودع البرامج. */
data class ProgramFeatureDependencies(
    val programRepository: ProgramRepository
)
