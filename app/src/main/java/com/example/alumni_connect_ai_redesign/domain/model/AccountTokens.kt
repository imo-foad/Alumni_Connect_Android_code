package com.example.alumni_connect_ai_redesign.domain.model

/**
 * أزواج التوكن الناتجة عن تسجيل الدخول.
 *
 * العقد بيرجّع `access_token` و`refresh_token` و`expires_at`؛ بنخزّن وقت
 * الانتهاء المطلق فقط، لأن التوكن بيفضل صالح عبر إعادة تشغيل التطبيق، فحساب
 * المدة لحظة القراءة هيكون غلط.
 *
 * `@Serializable` مش موجود هنا عن قصد: التحويل من استجابة الباك إند بيحصل في
 * طبقة `data/dto` لما الشبكة تتوصل، فالـ domain يفضل خالي من مكتبات التحويل.
 */
data class AccountTokens(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAtEpochSeconds: Long? = null
) {
    /** التوكن من غير نص فعلي مرفوض، لأنه مش هيفيد أي طلب. */
    fun isUsable(): Boolean = accessToken.isNotBlank()

    /** هل فيه refresh token صالح للتجديد؟ (التجديد نفسه مسؤولية مرحلة المصادقة). */
    fun hasRefreshToken(): Boolean = !refreshToken.isNullOrBlank()

    /** صلاحية التوكن بالنسبة للوقت الحالي، بهامش [EXPIRY_SKEW_SECONDS] ثانية. */
    fun expiryState(nowEpochSeconds: Long): TokenExpiry {
        val expiresAt = expiresAtEpochSeconds ?: return TokenExpiry.UNKNOWN
        return if (nowEpochSeconds + EXPIRY_SKEW_SECONDS >= expiresAt) {
            TokenExpiry.EXPIRED
        } else {
            TokenExpiry.VALID
        }
    }

    companion object {
        const val EXPIRY_SKEW_SECONDS: Long = 30L
    }
}

/** UNKNOWN = السيرفر ما بعتش وقت انتهاء، فبنعتبره صالح لحد ما يرفضه. */
enum class TokenExpiry { VALID, EXPIRED, UNKNOWN }
