package com.example.alumni_connect_ai_redesign.feature.account.di

import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/** اعتماديات شاشة إجراءات الحساب (تبديل هوية / تسجيل خروج). */
data class AccountFeatureDependencies(
    val sessionRepository: SessionRepository
)
