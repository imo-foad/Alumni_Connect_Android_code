package com.example.alumni_connect_ai_redesign.feature.register.di

import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository

/**
 * اعتماديات حزمة التسجيل.
 *
 * الحزمة محتاجة [AuthRepository] عشان تنشئ الحساب، و[PendingRegistrationStore]
 * عشان تحفظ الإيميل والباسورد لشاشة تأكيد البريد — مفيش جلسة تتفتح هنا، لأن
 * الحساب بيفضل "بانتظار تأكيد البريد" لحد شاشة ٠٥.
 */
data class RegisterFeatureDependencies(
    val authRepository: AuthRepository,
    val pendingRegistrationStore: PendingRegistrationStore
)
