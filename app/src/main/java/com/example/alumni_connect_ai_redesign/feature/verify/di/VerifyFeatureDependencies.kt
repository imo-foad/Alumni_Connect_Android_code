package com.example.alumni_connect_ai_redesign.feature.verify.di

import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository

/**
 * اعتماديات حزمة تأكيد البريد (شاشتا ٠٥ و٠٦).
 *
 * محتاجة [AuthRepository] بس — مفيش جلسة هنا، لأن الحساب لسه مش مفعّل.
 */
data class VerifyFeatureDependencies(
    val authRepository: AuthRepository
)
