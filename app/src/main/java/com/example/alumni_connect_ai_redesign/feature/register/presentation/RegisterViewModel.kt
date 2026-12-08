package com.example.alumni_connect_ai_redesign.feature.register.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.feature.register.domain.RegisterFieldError
import com.example.alumni_connect_ai_redesign.feature.register.domain.RegisterValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** الوجهة اللي الشاشة بتطلبها بعد نجاح التسجيل. */
enum class RegisterDestination { EMAIL_CONFIRMATION }

/** اللافتة اللي تظهر فوق الحقول لو الخادم رفض الطلب. */
sealed interface RegisterBanner {
    /** البريد مسجّل بالفعل (409). */
    data object EmailAlreadyRegistered : RegisterBanner

    /** أي فشل تاني (شبكة، خادم...) بنصه المترجم. */
    data class Failure(val error: AppError) : RegisterBanner
}

/**
 * حالة شاشة التسجيل كاملة.
 *
 * كل حقل عنده خطأ تحقق خاص بيه، واللافتة للفشل اللي جاي من الخادم.
 * [showErrorBorders] بتحدد الحدود الحمراء لكل الحقول (زي ما التصميم بيرسمها
 * في حالات الخطأ).
 */
data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val referralCode: String = "",
    val fullNameError: RegisterFieldError? = null,
    val emailError: RegisterFieldError? = null,
    val phoneError: RegisterFieldError? = null,
    val passwordError: RegisterFieldError? = null,
    val referralError: RegisterFieldError? = null,
    val banner: RegisterBanner? = null,
    val isSubmitting: Boolean = false,
    val destination: RegisterDestination? = null
) {
    /** الحد الأحمر بيتفعّل من أي خطأ: تحقق محلي أو رفض من الخادم. */
    val showErrorBorders: Boolean
        get() = banner != null ||
            fullNameError != null ||
            emailError != null ||
            phoneError != null ||
            passwordError != null ||
            referralError != null
}

/**
 * ViewModel شاشة التسجيل — نفس نمط شاشة الدخول:
 *
 * 1. تحقق محلي لكل الحقول قبل أي طلب.
 * 2. نداء [AuthRepository.register] مع حالة تحميل على الزر.
 * 3. عند النجاح: إعلان الوجهة (تأكيد البريد) — من غير فتح جلسة، لأن الحساب
 *    محتاج تأكيد بريد الأول.
 * 4. عند الفشل: لافتة بالنص المناسب، والمدخلات بتفضل زي ما هي.
 */
class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = mutableState.asStateFlow()

    fun onFullNameChange(value: String) {
        mutableState.update {
            it.copy(fullName = value, fullNameError = null, banner = null)
        }
    }

    fun onEmailChange(value: String) {
        mutableState.update {
            it.copy(email = value, emailError = null, banner = null)
        }
    }

    fun onPhoneChange(value: String) {
        mutableState.update {
            it.copy(phone = value, phoneError = null, banner = null)
        }
    }

    fun onPasswordChange(value: String) {
        mutableState.update {
            it.copy(password = value, passwordError = null, banner = null)
        }
    }

    fun onReferralChange(value: String) {
        mutableState.update {
            it.copy(referralCode = value, referralError = null, banner = null)
        }
    }

    /** زر "إنشاء الحساب" — آمن لو اتضغط أكتر من مرة أثناء الطلب. */
    fun submit() {
        val current = mutableState.value
        if (current.isSubmitting) return

        val fullNameError = RegisterValidation.validateFullName(current.fullName)
        val emailError = RegisterValidation.validateEmail(current.email)
        val phoneError = RegisterValidation.validatePhone(current.phone)
        val passwordError = RegisterValidation.validatePassword(current.password)
        val referralError = RegisterValidation.validateReferral(current.referralCode)

        if (fullNameError != null || emailError != null || phoneError != null ||
            passwordError != null || referralError != null
        ) {
            mutableState.update {
                it.copy(
                    fullNameError = fullNameError,
                    emailError = emailError,
                    phoneError = phoneError,
                    passwordError = passwordError,
                    referralError = referralError,
                    banner = null
                )
            }
            return
        }

        val request = RegisterRequest(
            fullName = current.fullName.trim(),
            email = current.email.trim(),
            phone = current.phone.trim().ifEmpty { null },
            password = current.password,
            referralCode = current.referralCode.trim()
        )

        viewModelScope.launch {
            mutableState.update { it.copy(isSubmitting = true, banner = null) }

            when (val result = authRepository.register(request)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        destination = RegisterDestination.EMAIL_CONFIRMATION
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        banner = result.error.toBanner()
                    )
                }
            }
        }
    }

    /** تصفير اللافتة (بيحصل تلقائياً عند تعديل أي حقل برضه). */
    fun dismissBanner() {
        mutableState.update { it.copy(banner = null) }
    }

    /** تحويل خطأ الخادم للافتة المناسبة — البريد المسجّل ليه نصه الخاص. */
    private fun AppError.toBanner(): RegisterBanner {
        if (this is AppError.Conflict) {
            return if (this.code == FakeAuthRepository.EMAIL_TAKEN_CODE) {
                RegisterBanner.EmailAlreadyRegistered
            } else {
                RegisterBanner.Failure(this)
            }
        }
        return RegisterBanner.Failure(this)
    }
}
