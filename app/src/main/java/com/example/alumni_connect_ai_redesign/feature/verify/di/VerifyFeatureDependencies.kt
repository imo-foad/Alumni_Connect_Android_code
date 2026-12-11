package com.example.alumni_connect_ai_redesign.feature.verify.di

import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/**
 * اعتماديات حزمة تأكيد البريد (شاشتا ٠٥ و٠٦).
 *
 * [authRepository] للدخول بعد التأكيد وإعادة إرسال الرسالة، [sessionRepository]
 * لحفظ الجلسة اللي بتفتح التطبيق، و[PendingRegistrationStore] عشان الدخول
 * يستخدم الإيميل والباسورد اللي المستخدم كتبهم في التسجيل من غير ما يعيدهم.
 */
data class VerifyFeatureDependencies(
    val authRepository: AuthRepository,
    val sessionRepository: SessionRepository,
    val pendingRegistrationStore: PendingRegistrationStore
)
