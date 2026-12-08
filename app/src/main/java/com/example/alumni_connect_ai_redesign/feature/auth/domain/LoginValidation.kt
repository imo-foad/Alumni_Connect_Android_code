package com.example.alumni_connect_ai_redesign.feature.auth.domain

/** أنواع أخطاء الحقول — النص المعروض بيتحدد في طبقة العرض. */
enum class LoginFieldError {
    /** الحقل فاضي. */
    EMPTY,

    /** مش بريد إلكتروني صحيح ولا رقم موبايل مصري صحيح. */
    INVALID_IDENTIFIER,

    /** كلمة المرور أقصر من الحد الأدنى. */
    PASSWORD_TOO_SHORT
}

/**
 * قواعد التحقق في شاشة الدخول — دالة نقية بدون Android، فبتتختبر على JVM مباشرة.
 *
 * حقل الدخول في التصميم "البريد الإلكتروني أو هاتف"، فالتحقق بيقبل الشكلين:
 * بريد إلكتروني، أو رقم موبايل مصري (010/011/012/015 مع أو بدون ‎+20 أو 0020
 * أو الصفر). كلمة المرور الحد الأدنى ٦ أحرف — نفس الحد الأدنى في Supabase.
 */
object LoginValidation {

    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_PATTERN =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")

    private val EGYPT_MOBILE_PATTERN =
        Regex("^[+]?[0-9]{8,15}$")

    /** أي رقم دولي بصيغة E.164 (+12125550120) — حسابات العرض التجريبية أرقام أمريكية. */
    private val INTERNATIONAL_PHONE_PATTERN = Regex("^\\+\\d{8,15}$")

    fun validateIdentifier(value: String): LoginFieldError? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return LoginFieldError.EMPTY
        if (EMAIL_PATTERN.matches(trimmed)) return null
        val digitsOnly = trimmed.filter { it.isDigit() || it == '+' }
        if (EGYPT_MOBILE_PATTERN.matches(digitsOnly)) return null
        if (INTERNATIONAL_PHONE_PATTERN.matches(digitsOnly)) return null
        return LoginFieldError.INVALID_IDENTIFIER
    }

    fun validatePassword(value: String): LoginFieldError? = when {
        value.isEmpty() -> LoginFieldError.EMPTY
        value.length < MIN_PASSWORD_LENGTH -> LoginFieldError.PASSWORD_TOO_SHORT
        else -> null
    }
}
