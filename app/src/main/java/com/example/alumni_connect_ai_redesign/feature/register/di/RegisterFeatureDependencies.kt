package com.example.alumni_connect_ai_redesign.feature.register.di

import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository

/**
 * اعتماديات حزمة التسجيل.
 *
 * الحزمة محتاجة [AuthRepository] بس — مفيش جلسة تتفتح هنا، لأن الحساب
 * بيفضل "بانتظار تأكيد البريد" لحد شاشة ٠٥.
 */
data class RegisterFeatureDependencies(
    val authRepository: AuthRepository
)
