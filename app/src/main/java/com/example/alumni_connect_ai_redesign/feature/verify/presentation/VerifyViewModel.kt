package com.example.alumni_connect_ai_redesign.feature.verify.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerificationStatus
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.feature.verify.domain.VerifyFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** أقصى عدد محاولات لإعادة إرسال رسالة التأكيد — نفس رقم التصميم. */
const val VERIFY_MAX_RESEND_ATTEMPTS = 5

/** رسالة قصيرة تحت زر إعادة الإرسال. */
sealed interface VerifyMessage {
    /** الفحص رجع "لسه معلّق" — البريد ما اتأكّدش. */
    data object StillPending : VerifyMessage

    /** الإرسال نجح وبدأت المهلة. */
    data object Resent : VerifyMessage

    /** خلصت المحاولات المسموحة. */
    data object AttemptsExhausted : VerifyMessage

    /** الباسورد اللي اتسجّل بيه بقى غلط (اتغيّر من مكان تاني). */
    data object WrongPassword : VerifyMessage

    /** فشل تاني (شبكة، خادم...) بنصه المترجم. */
    data class Failure(val error: AppError) : VerifyMessage
}

/**
 * حالة شاشة ٠٥ (بانتظار فتح رابط التأكيد).
 *
 * [resendSecondsLeft] هي المهلة اللي بترجع من الخادم بعد كل إرسال، وبتنقص
 * ثانية كل ثانية لحد ما توصل صفر — الزر بيفضل مقفول في خلالها.
 */
data class VerifyUiState(
    val email: String = "",
    val maskedEmail: String = "",
    val status: EmailVerificationStatus = EmailVerificationStatus.PENDING,
    val confirmedAtEpochMillis: Long? = null,
    val isChecking: Boolean = false,
    val isResending: Boolean = false,
    val resendSecondsLeft: Int = 0,
    val resendAttemptsLeft: Int = VERIFY_MAX_RESEND_ATTEMPTS,
    val message: VerifyMessage? = null,
    /** بتتحول لـ true لما الفحص يرجع "مؤكَّد" — الشاشة بتنتقل وقتها. */
    val navigateToConfirmed: Boolean = false
) {
    /** الزر بيتفتح بعد انتهاء المهلة، وبشرط إن فيه محاولات متبقية. */
    val canResend: Boolean
        get() = !isResending && resendSecondsLeft == 0 && resendAttemptsLeft > 0
}

/**
 * ViewModel شاشة ٠٥.
 *
 * 1. "رجعت من البريد · تحقّق من الحالة" → [checkStatus]: فحص عند الخادم،
 *    سبينر على الزر، ولو رجع "مؤكَّد" بنعلن الانتقال لشاشة ٠٦.
 * 2. "إعادة إرسال الرابط" → [resend]: طلب صريح، وبعده مهلة تنازلية من الخادم،
 *    ومحدودية عدد المحاولات.
 *
 * الشاشة نفسها مش عارفة مستودع ولا شبكة — كل التعامل هنا.
 */
class VerifyViewModel(
    private val authRepository: AuthRepository,
    private val email: String,
    private val sessionRepository: SessionRepository,
    private val pendingRegistrationStore: PendingRegistrationStore
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        VerifyUiState(email = email, maskedEmail = VerifyFormat.maskEmail(email))
    )
    val state: StateFlow<VerifyUiState> = mutableState.asStateFlow()

    private var countdownJob: Job? = null

    fun checkStatus() {
        if (mutableState.value.isChecking) return

        // فيه تسجيل معلّق من شاشة ٠٤: الباسورد محفوظ في الذاكرة، فبنحاول ندخل
        // بيه على طول. لو البريد اتأكد الدخول بينجح وبنروح للتطبيق، ولو لسه
        // الخادم بيرد EMAIL_NOT_CONFIRMED بنعرض "لسه معلّق" من غير ما نطلب
        // من المستخدم يكتب أي حاجة تاني.
        val pending = pendingRegistrationStore.pendingFor(email)
        if (pending != null) {
            signInWithStoredCredentials(pending)
            return
        }

        mutableState.update { it.copy(isChecking = true, message = null) }

        viewModelScope.launch {
            when (val result = authRepository.checkEmailVerification(email)) {
                is AppResult.Success -> {
                    val verification = result.value
                    val confirmed = verification.status == EmailVerificationStatus.CONFIRMED
                    mutableState.update {
                        it.copy(
                            isChecking = false,
                            status = verification.status,
                            confirmedAtEpochMillis = verification.confirmedAtEpochMillis,
                            navigateToConfirmed = confirmed,
                            message = if (confirmed) null else VerifyMessage.StillPending
                        )
                    }
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isChecking = false, message = VerifyMessage.Failure(result.error))
                }
            }
        }
    }

    fun resend() {
        val current = mutableState.value
        if (!current.canResend) return
        mutableState.update { it.copy(isResending = true, message = null) }

        val pending = pendingRegistrationStore.pendingFor(email)

        viewModelScope.launch {
            val result = if (pending != null) {
                authRepository.resendRegistrationConfirmation(pending)
            } else {
                authRepository.resendVerificationEmail(email)
            }

            when (result) {
                is AppResult.Success -> {
                    val outcome = result.value
                    val left = outcome.attemptsLeft ?: (current.resendAttemptsLeft - 1)
                    mutableState.update {
                        it.copy(
                            isResending = false,
                            resendAttemptsLeft = left.coerceAtLeast(0),
                            message = VerifyMessage.Resent
                        )
                    }
                    startCountdown(outcome.retryAfterSeconds)
                }

                is AppResult.Failure -> {
                    val error = result.error
                    val code = error.serverCode()
                    mutableState.update {
                        it.copy(
                            isResending = false,
                            message = when {
                                code == "EMAIL_RESEND_MAX_ATTEMPTS" -> VerifyMessage.AttemptsExhausted
                                code == "RESEND_ATTEMPTS_EXHAUSTED" -> VerifyMessage.AttemptsExhausted
                                code == "EMAIL_RESEND_COOLDOWN" -> VerifyMessage.Resent
                                else -> VerifyMessage.Failure(error)
                            }
                        )
                    }
                    if (code == "EMAIL_RESEND_COOLDOWN") {
                        startCountdown((error as AppError.RateLimited).retryAfterSeconds?.toInt() ?: 60)
                    }
                }
            }
        }
    }

    /**
     * الدخول بالإيميل والباسورد المحفوظين بعد التأكيد.
     *
     * نجاح = الجلسة بتتحفظ والانتقال للتطبيق. فشل `EMAIL_NOT_CONFIRMED` = البريد
     * لسه ما اتأكدش (المستخدم رجع من غير ما يدوس على الرابط).
     */
    private fun signInWithStoredCredentials(pending: RegisterRequest) {
        mutableState.update { it.copy(isChecking = true, message = null) }

        viewModelScope.launch {
            when (val result = authRepository.signIn(pending.email, pending.password)) {
                is AppResult.Success -> {
                    val saved = runCatching { sessionRepository.save(result.value) }
                    if (saved.isFailure) {
                        mutableState.update {
                            it.copy(
                                isChecking = false,
                                message = VerifyMessage.Failure(AppError.SecureStorage)
                            )
                        }
                        return@launch
                    }
                    pendingRegistrationStore.clear()
                    mutableState.update {
                        it.copy(isChecking = false, navigateToConfirmed = true)
                    }
                }

                is AppResult.Failure -> {
                    val error = result.error
                    val notConfirmed = error is AppError.Validation &&
                        error.code?.trim()?.equals("EMAIL_NOT_CONFIRMED", ignoreCase = true) == true
                    mutableState.update {
                        it.copy(
                            isChecking = false,
                            message = when {
                                notConfirmed -> VerifyMessage.StillPending
                                error == AppError.Unauthorized -> VerifyMessage.WrongPassword
                                else -> VerifyMessage.Failure(error)
                            }
                        )
                    }
                }
            }
        }
    }

    /** كود الخادم بأحرف كبيرة، أو `null` لو الخطأ مش جاي من الخادم بكود. */
    private fun AppError.serverCode(): String? = when (this) {
        is AppError.Validation -> code
        is AppError.Conflict -> code
        is AppError.RateLimited -> code
        is AppError.ServerError -> code
        else -> null
    }?.trim()?.uppercase()

    /** المهلة التنازلية — كل ثانية بتنقص، ولما توصل صفر الزر بيتفتح. */
    private fun startCountdown(seconds: Int) {
        countdownJob?.cancel()
        mutableState.update { it.copy(resendSecondsLeft = seconds) }
        countdownJob = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                delay(1_000L)
                left -= 1
                mutableState.update { it.copy(resendSecondsLeft = left) }
            }
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }
}

/**
 * حالة شاشة ٠٦ (تم تأكيد البريد).
 *
 * [confirmedDate] جاهزة للعرض (`٣٠ نوفمبر ٢٠٢٦`)، وبتتنسّق هنا مش في الشاشة.
 */
data class VerifiedUiState(
    val maskedEmail: String = "",
    val confirmedDate: String? = null,
    val isLoading: Boolean = true,
    val error: AppError? = null
)

/**
 * ViewModel شاشة ٠٦ — بتقرأ وقت التأكيد من المستودع مرة واحدة عند الفتح،
 * عشان التاريخ المعروض يبقى من الخادم مش من الشاشة.
 */
class VerifiedViewModel(
    private val authRepository: AuthRepository,
    private val email: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        VerifiedUiState(maskedEmail = VerifyFormat.maskEmail(email))
    )
    val state: StateFlow<VerifiedUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepository.checkEmailVerification(email)) {
                is AppResult.Success -> {
                    val confirmedAt = result.value.confirmedAtEpochMillis
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            confirmedDate = confirmedAt?.let { millis ->
                                VerifyFormat.confirmationDate(millis)
                            }
                        )
                    }
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }
}
