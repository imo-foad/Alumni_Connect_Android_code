package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerificationStatus
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.model.ResendOutcome
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * تنفيذ مؤقت للمصادقة — بيخلي شاشتي الدخول والتسجيل تتصرفوا زي الحقيقيين
 * قبل وجود الباك إند:
 *
 * تسجيل الدخول:
 * - أي بريد/موبايل صحيح + كلمة المرور [DEMO_PASSWORD] = نجاح.
 * - كلمة مرور غير [DEMO_PASSWORD] = فشل 401 (لافتة الخطأ الحمراء زي شاشة ٠٣).
 * - أي بريد/موبايل فيه كلمة "offline" = فشل شبكة.
 *
 * إنشاء حساب:
 * - أي بيانات صحيحة = نجاح (يعني "اتبعت بريد التأكيد")، من غير جلسة.
 * - بريد بيبدأ بـ "taken" = تعارض 409 (البريد مسجّل بالفعل).
 * - كود مكتوب ومش بيبدأ بـ "SYNTH-" = رفض تحقق 400 (الفاضي مقبول).
 *
 * تأكيد البريد (شاشتا ٠٥ و٠٦):
 * - الفحص بيرجّع "مؤكَّد" فوراً لأي بريد عادي، فالمستخدم بيشوف شاشة ٠٦ من أول ضغطة.
 * - أي بريد بيبدأ بـ "pending" بيرجّع "لسه معلّق" — للتجربة برضه.
 * - أي بريد فيه "offline" = فشل شبكة.
 * - إعادة الإرسال: حتى [MAX_RESEND_ATTEMPTS] محاولات، وبعدها رفض تحقق 400،
 *   وكل محاولة ناجحة بترجّع مهلة [RESEND_COOLDOWN_SECONDS] ثانية.
 *
 * [latencyMillis] بيحاكي زمن الشبكة عشان حالة التحميل على الزر تتشاف فعلاً.
 * مفيش أي كتابة على الجهاز ولا توكن حقيقي.
 */
class FakeAuthRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 900L,
    private val demoAccount: DemoAccount = DemoAccount()
) : AuthRepository {

    private val mutex = Mutex()
    /** عدد مرات إعادة الإرسال لكل بريد — في الذاكرة، وبيتصفّر مع عملية جديدة. */
    private val resendAttempts = mutableMapOf<String, Int>()

    override suspend fun signIn(identifier: String, password: String): AppResult<AccountTokens> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (identifier.contains(OFFLINE_MARKER, ignoreCase = true)) {
            return AppResult.Failure(AppError.NoInternet)
        }
        if (password != DEMO_PASSWORD) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        demoAccount.signedInWith(identifier)
        return AppResult.Success(
            AccountTokens(
                accessToken = "fake-access-token",
                refreshToken = "fake-refresh-token",
                expiresAtEpochSeconds = null
            )
        )
    }

    override suspend fun register(request: RegisterRequest): AppResult<Unit> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (request.email.contains(OFFLINE_MARKER, ignoreCase = true)) {
            return AppResult.Failure(AppError.NoInternet)
        }
        if (request.email.startsWith(TAKEN_MARKER, ignoreCase = true)) {
            return AppResult.Failure(AppError.Conflict(code = EMAIL_TAKEN_CODE))
        }
        val referral = request.referralCode
        val referralValid = referral.startsWith(REFERRAL_PREFIX, ignoreCase = true) &&
            referral.length > REFERRAL_PREFIX.length
        if (!referralValid) {
            return AppResult.Failure(AppError.Validation(code = REFERRAL_CODE_INVALID))
        }
        return AppResult.Success(Unit)
    }

    override suspend fun checkEmailVerification(email: String): AppResult<EmailVerification> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (email.contains(OFFLINE_MARKER, ignoreCase = true)) {
            return AppResult.Failure(AppError.NoInternet)
        }
        val staysPending = email.startsWith(PENDING_MARKER, ignoreCase = true)
        return AppResult.Success(
            EmailVerification(
                email = email,
                status = if (staysPending) {
                    EmailVerificationStatus.PENDING
                } else {
                    EmailVerificationStatus.CONFIRMED
                },
                confirmedAtEpochMillis = if (staysPending) null else System.currentTimeMillis()
            )
        )
    }

    override suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (email.contains(OFFLINE_MARKER, ignoreCase = true)) {
            return AppResult.Failure(AppError.NoInternet)
        }
        return mutex.withLock {
            val used = resendAttempts[email] ?: 0
            if (used >= MAX_RESEND_ATTEMPTS) {
                return@withLock AppResult.Failure(AppError.Validation(code = RESEND_EXHAUSTED_CODE))
            }
            resendAttempts[email] = used + 1
            AppResult.Success(
                ResendOutcome(
                    retryAfterSeconds = RESEND_COOLDOWN_SECONDS,
                    attemptsLeft = MAX_RESEND_ATTEMPTS - (used + 1)
                )
            )
        }
    }

    companion object {
        /** كلمة المرور اللي بتنجح في الوضع التجريبي. */
        const val DEMO_PASSWORD = "password123"

        /** علامة في البريد/الموبايل بتخلي الطلب يفشل كأن مفيش شبكة. */
        const val OFFLINE_MARKER = "offline"

        /** أي بريد بيبدأ بالكلمة دي بيرجّع "البريد مسجّل بالفعل". */
        const val TAKEN_MARKER = "taken"

        /** بادئة المعرّف التجريبي — زي ما التصميم بيكتبها. */
        const val REFERRAL_PREFIX = "SYNTH-"

        /** كود الخطأ الثابت للبريد المسجّل — للتفريعات المنطقية فقط. */
        const val EMAIL_TAKEN_CODE = "EMAIL_ALREADY_REGISTERED"

        /** كود الخطأ الثابت للمعرّف غير الصالح. */
        const val REFERRAL_CODE_INVALID = "REFERRAL_CODE_INVALID"

        /** أي بريد بيبدأ بالكلمة دي بيفضل "لسه معلّق" في شاشة ٠٥. */
        const val PENDING_MARKER = "pending"

        /** أقصى عدد محاولات لإعادة إرسال رسالة التأكيد. */
        const val MAX_RESEND_ATTEMPTS = 5

        /** المهلة اللي بيرجّعها الخادم بعد كل إرسال (ثانية). */
        const val RESEND_COOLDOWN_SECONDS = 60

        /** كود الخطأ لما المحاولات تخلص. */
        const val RESEND_EXHAUSTED_CODE = "RESEND_ATTEMPTS_EXHAUSTED"
    }
}
