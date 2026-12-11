package com.example.alumni_connect_ai_redesign.feature.register.domain

import com.example.alumni_connect_ai_redesign.core.common.PhoneFormat

/** أنواع أخطاء حقول التسجيل — النص المعروض بيتحدد في طبقة العرض. */
enum class RegisterFieldError {
    /** الحقل الإلزامي فاضي. */
    EMPTY,

    /** الاسم قصير زيادة. */
    NAME_TOO_SHORT,

    /** مش بريد إلكتروني صحيح. */
    INVALID_EMAIL,

    /** رقم مش موبايل مصري صحيح. */
    INVALID_PHONE,

    /** كلمة المرور أقل من ١٠ أحرف. */
    PASSWORD_TOO_SHORT,

    /** المعرّف التجريبي مش بيبدأ بـ SYNTH-. */
    INVALID_REFERRAL
}

/**
 * قواعد التحقق في شاشة التسجيل — دالة نقية بدون Android، فبتتختبر على JVM.
 *
 * القواعد من التصميم نفسه: الاسم والبريد وكلمة المرور والمعرّف التجريبي إلزاميين،
 * والهاتف اختياري، وكلمة المرور "١٠ أحرف على الأقل"، والمعرّف بيبدأ بـ SYNTH-.
 */
object RegisterValidation {

    const val MIN_PASSWORD_LENGTH = 10

    const val REFERRAL_PREFIX = "SYNTH-"

    private const val MIN_NAME_LENGTH = 3

    private val EMAIL_PATTERN =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")

    private val EGYPT_MOBILE_PATTERN =
        Regex("^[+]?[0-9]{8,15}$")

    fun validateFullName(value: String): RegisterFieldError? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> RegisterFieldError.EMPTY
            trimmed.length < MIN_NAME_LENGTH -> RegisterFieldError.NAME_TOO_SHORT
            else -> null
        }
    }

    fun validateEmail(value: String): RegisterFieldError? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> RegisterFieldError.EMPTY
            !EMAIL_PATTERN.matches(trimmed) -> RegisterFieldError.INVALID_EMAIL
            else -> null
        }
    }

    /**
     * الهاتف اختياري: فاضي = مقبول، وغير فاضي لازم يتحوّل لرقم E.164 صالح.
     *
     * بنتحقق بالصيغة اللي هتتبعت للخادم بالظبط، مش بصيغة محلية أوسع: الرقم
     * المحلي بيتحوّل الأول ([normalizedPhone]) وبعدها بنقيسه على E.164.
     */
    fun validatePhone(value: String): RegisterFieldError? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        return if (PhoneFormat.toE164(trimmed) != null) null else RegisterFieldError.INVALID_PHONE
    }

    /** الرقم اللي بيتبعت للخادم: E.164، أو `null` لو المستخدم سابه فاضي. */
    fun normalizedPhone(value: String): String? = PhoneFormat.toE164(value)

    fun validatePassword(value: String): RegisterFieldError? = when {
        value.isEmpty() -> RegisterFieldError.EMPTY
        value.length < MIN_PASSWORD_LENGTH -> RegisterFieldError.PASSWORD_TOO_SHORT
        else -> null
    }

    /**
     * المعرّف التجريبي إلزامي — إطار ٠٤ مرسوم عليه وسم "إلزامي": فاضي = خطأ،
     * ولو مكتوب لازم يبدأ بـ SYNTH- ويكمّل بعده.
     */
    fun validateReferral(value: String): RegisterFieldError? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> RegisterFieldError.EMPTY
            !trimmed.startsWith(REFERRAL_PREFIX, ignoreCase = true) ->
                RegisterFieldError.INVALID_REFERRAL
            trimmed.length <= REFERRAL_PREFIX.length -> RegisterFieldError.INVALID_REFERRAL
            else -> null
        }
    }
}
