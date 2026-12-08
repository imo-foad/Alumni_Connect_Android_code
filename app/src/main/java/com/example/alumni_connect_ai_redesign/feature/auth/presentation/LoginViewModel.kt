package com.example.alumni_connect_ai_redesign.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.feature.auth.domain.LoginFieldError
import com.example.alumni_connect_ai_redesign.feature.auth.domain.LoginValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** الوجهة اللي الشاشة بتطلبها بعد نجاح الدخول. */
enum class LoginDestination { FEED }

/** اللافتة اللي تظهر فوق الحقول (شاشة ٠٣). */
sealed interface LoginBanner {
    /** بيانات غلط — النص المعتمد في التصميم. */
    data object InvalidCredentials : LoginBanner

    /** أي فشل تاني (شبكة، خادم...) بنصه المترجم. */
    data class Failure(val error: AppError) : LoginBanner
}

/**
 * حالة شاشة الدخول كاملة.
 *
 * [identifierError] و[passwordError] أخطاء تحقق محلية (بترسم حد أحمر ونص تحت الحقل)،
 * و[banner] خطأ من الخادم (بترسم اللافتة زي شاشة ٠٣). التمييز مقصود: التصميم
 * بيعرض اللافتة + حدود حمراء من غير نص تحت الحقول، وده اللي بيحصل لما [banner]
 * تكون غير null.
 */
data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val identifierError: LoginFieldError? = null,
    val passwordError: LoginFieldError? = null,
    val banner: LoginBanner? = null,
    val isSubmitting: Boolean = false,
    val destination: LoginDestination? = null
) {
    /** الحد الأحمر بيتفعّل من أي خطأ: تحقق محلي أو رفض من الخادم. */
    val showErrorBorders: Boolean
        get() = banner != null || identifierError != null || passwordError != null
}

/**
 * ViewModel شاشة الدخول — فيها الشغل الحقيقي:
 *
 * 1. تحقق محلي قبل أي طلب (مش بنبعت طلب عارفين إنه هيفشل).
 * 2. نداء [AuthRepository.signIn] مع حالة تحميل على الزر.
 * 3. عند النجاح: حفظ الجلسة في [SessionRepository] (عشان شاشة البداية تقرأها
 *    في التشغيل الجاي) وبعدها إعلان الوجهة.
 * 4. عند الفشل: لافتة بالنص المناسب، والمدخلات بتفضل زي ما هي عشان يعدّلها.
 */
class LoginViewModel(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = mutableState.asStateFlow()

    fun onIdentifierChange(value: String) {
        mutableState.update {
            it.copy(identifier = value, identifierError = null, banner = null)
        }
    }

    fun onPasswordChange(value: String) {
        mutableState.update {
            it.copy(password = value, passwordError = null, banner = null)
        }
    }

    /** زر "دخول" — آمن لو اتضغط أكتر من مرة أثناء الطلب. */
    fun submit() {
        val current = mutableState.value
        if (current.isSubmitting) return

        val identifierError = LoginValidation.validateIdentifier(current.identifier)
        val passwordError = LoginValidation.validatePassword(current.password)
        if (identifierError != null || passwordError != null) {
            mutableState.update {
                it.copy(
                    identifierError = identifierError,
                    passwordError = passwordError,
                    banner = null
                )
            }
            return
        }

        viewModelScope.launch {
            mutableState.update { it.copy(isSubmitting = true, banner = null) }

            when (val result = authRepository.signIn(current.identifier.trim(), current.password)) {
                is AppResult.Success -> {
                    val saved = runCatching { sessionRepository.save(result.value) }
                    mutableState.update {
                        if (saved.isSuccess) {
                            it.copy(isSubmitting = false, destination = LoginDestination.FEED)
                        } else {
                            it.copy(
                                isSubmitting = false,
                                banner = LoginBanner.Failure(AppError.SecureStorage)
                            )
                        }
                    }
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        banner = if (result.error == AppError.Unauthorized) {
                            LoginBanner.InvalidCredentials
                        } else {
                            LoginBanner.Failure(result.error)
                        }
                    )
                }
            }
        }
    }

    /** تصفير اللافتة (مثلاً بعد ما المستخدم يبدأ يعدّل المدخلات). */
    fun dismissBanner() {
        mutableState.update { it.copy(banner = null) }
    }
}
