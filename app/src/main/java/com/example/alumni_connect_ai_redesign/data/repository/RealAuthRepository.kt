package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.asAuthRejection
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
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
 * - التسجيل والتحقق وإعادة الإرسال لسه على [delegate] (الوهمي) في الجولة دي.
 */
class RealAuthRepository(
    private val api: ApiClient,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers,
    private val delegate: AuthRepository
) : AuthRepository {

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
        android.util.Log.d("AUTHDBG", "sent=" + body.toString())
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

    override suspend fun register(request: RegisterRequest): AppResult<Unit> =
        delegate.register(request)

    override suspend fun checkEmailVerification(email: String): AppResult<EmailVerification> =
        delegate.checkEmailVerification(email)

    override suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome> =
        delegate.resendVerificationEmail(email)

    companion object {
        const val PASSWORD_GRANT_PATH = "auth/v1/token?grant_type=password"
        const val FINALIZE_PATH = "functions/v1/finalize-registration"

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
