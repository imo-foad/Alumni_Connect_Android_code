package com.example.alumni_connect_ai_redesign.feature.credentials.di

import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/** اعتماديات حزمة الإنجازات (ثلاثة تبويبات من الإطار ٣٣). */
data class CredentialsFeatureDependencies(
    val credentialsRepository: CredentialsRepository,
    val projectsRepository: ProjectsRepository
)
