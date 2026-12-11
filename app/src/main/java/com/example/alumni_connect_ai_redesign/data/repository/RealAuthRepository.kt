package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PhoneFormat
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.asAuthRejection
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerificationStatus
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.model.ResendOutcome
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository

/**
 * تسجيل الدخول الحقيقي على Supabase (GoTrue password grant).
 *
 * - البريد: `{email, password}`. غير كده: الرقم بيتحوّل E.164 ويتبعت `{phone, password}`.
 * - مفيش Authorization على نداء الدخول، و`apikey` بس.
 * - لو الرد فيه `registration_synthetic_digest` بننادي finalize-registration
 *   بتوكن صريح، ومش بنرجّع التوكنات (يعني الـ ViewModel مش هيحفظها) إلا لو نجح.
 * - الحفظ بيعمله `LoginViewModel` عبر `SessionRepository.save`.
 * - التسجيل على دالة `functions/v1/register`، والتحقق وإعادة الإرسال بيتكلموا مع
 *   GoTrue ودالة التسجيل عن الحساب اللي اتسجل في نفس العملية، و[delegate] بيفضل
 *   للبريد اللي مفيش له حساب مسجّل في العملية دي.
 */
class RealAuthRepository(
    private val api: ApiClient,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers,
    private val delegate: AuthRepository
) : AuthRepository {

    /** آخر حساب اتسجل في العملية دي ولسه مستني تأكيد البريد — في الذاكرة بس. */
    @Volatile
    private var pendingRegistration: PendingRegistration? = null

    /** البريد بعد ما اتأكد: بنحتفظ بوقت التأكيد بدل كلمة المرور. */
    @Volatile
    private var confirmedEmail: ConfirmedEmail? = null

    /** عدد مرات إعادة إرسال رسالة التأكيد في العملية دي. */
    private var resendAttemptsUsed = 0

    override suspend fun signIn(identifier: String, password: String): AppResult<AccountTokens> {
                val trimmed = identifier.trim()
        val normalized = trimmed.filter { it.isDigit() || it == '+' }
        val phone = when {
            normalized.startsWith("+") -> normalized
            normalized.startsWith("00") -> "+" + normalized.drop(2)
            normalized.startsWith("0") -> "+20" + normalized.drop(1)
            normalized.startsWith("20") -> "+$normalized"
            else -> "+$normalized"
        }
        val body: Map<String, Any?> = if (trimmed.contains('@')) {
            mapOf("email" to trimmed, "password" to password)
        } else {
            mapOf("phone" to phone, "password" to password)
        }
        val raw = apiCall(dispatchers) { api.post(PASSWORD_GRANT_PATH, body) }
        val json = when (raw) {
            is AppResult.Failure -> return AppResult.Failure(raw.error.asAuthRejection())
            is AppResult.Success -> raw.value
        }

        val dto = AuthDtoParser.session(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        val tokens = AuthMapper.toTokens(dto, clock.nowEpochSeconds())
            ?: return AppResult.Failure(AppError.MalformedResponse)

        if (dto.registration_synthetic_digest != null) {
            val finalized = apiCall(dispatchers) {
                api.post(FINALIZE_PATH, emptyMap(), ApiAuth.Bearer(tokens.accessToken))
            }
            if (finalized is AppResult.Failure) return AppResult.Failure(finalized.error)
        }
        return AppResult.Success(tokens)
    }

    override suspend fun register(request: RegisterRequest): AppResult<Unit> {
        val email = request.email.trim()
        val phone = request.phone?.trim()?.takeIf { it.isNotEmpty() }
        val fullName = request.fullName.trim()
        val syntheticId = request.referralCode.trim()

        // نفس حقول شاشة ٠٤ وبنفس أسماء دالة التسجيل على الباك إند.
        val body = linkedMapOf<String, Any?>(
            "email" to email,
            "password" to request.password,
            "full_name" to fullName,
            "synthetic_id" to syntheticId
        )
        if (phone != null) body["phone"] = phone

        val raw = apiCall(dispatchers) { api.post(REGISTER_PATH, body) }
        if (raw is AppResult.Failure) return AppResult.Failure(raw.error)

        // الحساب اتعمل على الخادم ولسه مستني تأكيد البريد. بنحتفظ بالبيانات في
        // الذاكرة بس (مفيش كتابة على الجهاز) عشان شاشتا ٠٥ و٠٦ يسألوا عن الحالة
        // الحقيقية ويطلبوا إعادة الإرسال من غير ما المستخدم يكتب كلمة المرور تاني.
        pendingRegistration = PendingRegistration(
            email = email,
            password = request.password,
            fullName = fullName,
            syntheticId = syntheticId,
            phone = phone
        )
        confirmedEmail = null
        resendAttemptsUsed = 0
        return AppResult.Success(Unit)
    }

    override suspend fun resendRegistrationConfirmation(request: RegisterRequest): AppResult<ResendOutcome> {
        val body: Map<String, Any?> = buildMap {
            put("email", request.email.trim().lowercase())
            PhoneFormat.toE164(request.phone)?.let { put("phone", it) }
            put("password", request.password)
            put("full_name", request.fullName.trim())
            put("synthetic_id", request.referralCode.trim().uppercase())
            put("resend_confirmation", true)
        }
        val raw = apiCall(dispatchers) { api.post("functions/v1/register", body) }
        return when (raw) {
            is AppResult.Failure -> AppResult.Failure(raw.error)
            is AppResult.Success -> {
                val json = MiniJson.asObject(raw.value)
                AppResult.Success(
                    ResendOutcome(
                        retryAfterSeconds = MiniJson.asLong(json?.get("resend_after_seconds"))
                            ?.toInt() ?: 60,
                        attemptsLeft = null
                    )
                )
            }
        }
    }

    override suspend fun checkEmailVerification(email: String): AppResult<EmailVerification> {
        val trimmed = email.trim()

        confirmedEmail?.takeIf { it.email.equals(trimmed, ignoreCase = true) }?.let { confirmed ->
            return AppResult.Success(
                EmailVerification(
                    email = confirmed.email,
                    status = EmailVerificationStatus.CONFIRMED,
                    confirmedAtEpochMillis = confirmed.confirmedAtEpochMillis
                )
            )
        }

        // مفيش حساب اتسجل في العملية دي: نسيب القرار للتنفيذ الاحتياطي زي الأول.
        val pending = pendingRegistration?.takeIf { it.email.equals(trimmed, ignoreCase = true) }
            ?: return delegate.checkEmailVerification(trimmed)

        val raw = apiCall(dispatchers) {
            api.post(PASSWORD_GRANT_PATH, mapOf("email" to pending.email, "password" to pending.password))
        }
        return when (raw) {
            // الدخول نجح يعني البريد اتأكد فعلاً. بنشيل كلمة المرور من الذاكرة.
            is AppResult.Success -> {
                val confirmedAt = confirmedAtMillis(raw.value)
                pendingRegistration = null
                confirmedEmail = ConfirmedEmail(pending.email, confirmedAt)
                AppResult.Success(
                    EmailVerification(
                        email = pending.email,
                        status = EmailVerificationStatus.CONFIRMED,
                        confirmedAtEpochMillis = confirmedAt
                    )
                )
            }

            is AppResult.Failure ->
                if (raw.error.isEmailNotConfirmed()) {
                    // "البريد لسه مش متأكد" مش خطأ: الشاشة بتعرضه كـ"لسه معلّق".
                    AppResult.Success(
                        EmailVerification(
                            email = pending.email,
                            status = EmailVerificationStatus.PENDING
                        )
                    )
                } else {
                    AppResult.Failure(raw.error.asAuthRejection())
                }
        }
    }

    override suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome> {
        val pending = pendingRegistration?.takeIf { it.email.equals(email.trim(), ignoreCase = true) }
            ?: return delegate.resendVerificationEmail(email.trim())

        // نفس دالة التسجيل، بس بطلب إعادة إرسال صريح: هي اللي بتحكم في المهلة
        // وفي أقصى عدد محاولات على الخادم.
        val body = linkedMapOf<String, Any?>(
            "email" to pending.email,
            "password" to pending.password,
            "full_name" to pending.fullName,
            "synthetic_id" to pending.syntheticId,
            "resend_confirmation" to true
        )
        pending.phone?.let { body["phone"] = it }

        return when (val raw = apiCall(dispatchers) { api.post(REGISTER_PATH, body) }) {
            is AppResult.Failure -> AppResult.Failure(raw.error.asResendRejection())
            is AppResult.Success -> {
                resendAttemptsUsed += 1
                AppResult.Success(
                    ResendOutcome(
                        retryAfterSeconds = retryAfterSeconds(raw.value) ?: RESEND_COOLDOWN_SECONDS,
                        attemptsLeft = (MAX_RESEND_ATTEMPTS - resendAttemptsUsed).coerceAtLeast(0)
                    )
                )
            }
        }
    }

    /** وقت تأكيد البريد من رد الدخول (`user.email_confirmed_at`). */
    private fun confirmedAtMillis(json: Any?): Long? {
        val user = MiniJson.asObject(MiniJson.asObject(json)?.get("user")) ?: return null
        val raw = user["email_confirmed_at"] as? String ?: return null
        return Iso8601.parseMillisOrNull(raw)
    }

    /** المهلة اللي حددها الخادم بعد إرسال رسالة التأكيد. */
    private fun retryAfterSeconds(json: Any?): Int? {
        val root = MiniJson.asObject(json) ?: return null
        return MiniJson.asLong(root["resend_after_seconds"])?.toInt()
    }

    /** GoTrue بيرفض الدخول قبل تأكيد البريد بالكود ده — يعني "لسه معلّق" مش خطأ. */
    private fun AppError.isEmailNotConfirmed(): Boolean =
        this is AppError.Validation && code.equals(EMAIL_NOT_CONFIRMED_CODE, ignoreCase = true)

    /** 429 من غير مهلة = المحاولات خلصت؛ بنحوّلها لكود الشاشة الموجود. */
    private fun AppError.asResendRejection(): AppError = when {
        this is AppError.RateLimited && retryAfterSeconds == null ->
            AppError.Validation(code = FakeAuthRepository.RESEND_EXHAUSTED_CODE)

        this is AppError.Validation && code.equals(EMAIL_RESEND_MAX_ATTEMPTS, ignoreCase = true) ->
            AppError.Validation(code = FakeAuthRepository.RESEND_EXHAUSTED_CODE)

        else -> this
    }

    /** بيانات الحساب اللي لسه مستني تأكيد — في الذاكرة بس، ومبتتكتبش على الجهاز. */
    private data class PendingRegistration(
        val email: String,
        val password: String,
        val fullName: String,
        val syntheticId: String,
        val phone: String?
    )

    /** البريد بعد التأكيد: بنحتفظ بوقت التأكيد وبنشيل كلمة المرور. */
    private data class ConfirmedEmail(val email: String, val confirmedAtEpochMillis: Long?)

    companion object {
        const val PASSWORD_GRANT_PATH = "auth/v1/token?grant_type=password"
        const val FINALIZE_PATH = "functions/v1/finalize-registration"

        /** دالة التسجيل العامة على الباك إند: بتنشئ مستخدم Auth وترسل رسالة التأكيد. */
        const val REGISTER_PATH = "functions/v1/register"

        /** كود GoTrue لما البريد لسه مش متأكد. */
        const val EMAIL_NOT_CONFIRMED_CODE = "email_not_confirmed"

        /** كود دالة التسجيل لما محاولات إعادة الإرسال تخلص. */
        const val EMAIL_RESEND_MAX_ATTEMPTS = "EMAIL_RESEND_MAX_ATTEMPTS"

        /** نفس أرقام الشاشة: مهلة ٦٠ ثانية و٥ محاولات. */
        const val RESEND_COOLDOWN_SECONDS = 60
        const val MAX_RESEND_ATTEMPTS = 5

        /** `01012345678` ← `+201012345678`. اللي بادئ بـ + أو 00 بيتحافظ عليه. */
        fun toE164(raw: String): String {
            val digits = raw.filter { it.isDigit() || it == '+' }
            return when {
                digits.startsWith("+") -> digits
                digits.startsWith("00") -> "+" + digits.drop(2)
                digits.startsWith("0") -> "+20" + digits.drop(1)
                digits.startsWith("20") -> "+$digits"
                else -> "+$digits"
            }
        }
    }
}
