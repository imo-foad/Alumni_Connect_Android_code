package com.example.alumni_connect_ai_redesign.feature.auth.di

import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/**
 * اعتماديات حزمة المصادقة.
 *
 * الحزمة بتاخد [AuthRepository] (المصادقة نفسها) و[SessionRepository]
 * (تخزين الجلسة بعد النجاح)، ومش بتعرف حاجة عن `AppContainer`.
 */
data class AuthFeatureDependencies(
    val authRepository: AuthRepository,
    val sessionRepository: SessionRepository
)
