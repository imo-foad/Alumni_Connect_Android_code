package com.example.alumni_connect_ai_redesign.feature.verify.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/**
 * مصنع شاشة ٠٥ — بياخد البريد من المسار عشان الشاشة تعرف تعرضه، ومعاه الجلسة
 * (لحفظ التوكنات بعد التأكيد) وبيانات التسجيل المعلّق (عشان الدخول من غير
 * ما المستخدم يكتب الإيميل والباسورد تاني).
 */
class VerifyViewModelFactory(
    private val authRepository: AuthRepository,
    private val email: String,
    private val sessionRepository: SessionRepository,
    private val pendingRegistrationStore: PendingRegistrationStore
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VerifyViewModel::class.java)) {
            return VerifyViewModel(
                authRepository = authRepository,
                email = email,
                sessionRepository = sessionRepository,
                pendingRegistrationStore = pendingRegistrationStore
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع شاشة ٠٦ — نفس البريد، وقراءة وقت التأكيد من المستودع. */
class VerifiedViewModelFactory(
    private val authRepository: AuthRepository,
    private val email: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VerifiedViewModel::class.java)) {
            return VerifiedViewModel(authRepository = authRepository, email = email) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
