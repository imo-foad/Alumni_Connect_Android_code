package com.example.alumni_connect_ai_redesign.core.common

/**
 * صيغة رقم الهاتف — مصدر واحد للتحويل لـ E.164.
 *
 * الخادم (`functions/v1/register`) بيشيل المسافات والأقواس والشرطات وبعدها
 * بيقبل `^\+[1-9][0-9]{7,14}$` بس. المستخدم بيكتب الرقم المصري بالطريقة
 * المحلية (`01012345678`)، فبنحوّله هنا قبل الإرسال بدل ما الخادم يرفضه.
 */
object PhoneFormat {

    const val EGYPT_COUNTRY_CODE = "+20"

    private val E164 = Regex("^\\+[1-9][0-9]{7,14}$")

    /** الأرقام و`+` بس — نفس اللي الخادم بيعمله قبل التحقق. */
    private fun digitsOnly(raw: String): String = raw.filter { it.isDigit() || it == '+' }

    /**
     * الرقم بصيغة E.164، أو `null` لو فاضي أو مش رقم صالح.
     *
     * - `01012345678` ← `+201012345678`
     * - `1012345678` ← `+201012345678`
     * - `00201012345678` ← `+201012345678`
     * - `+20 101 234 5678` ← `+201012345678`
     */
    fun toE164(raw: String?): String? {
        val digits = digitsOnly(raw ?: "")
        if (digits.isEmpty()) return null
        val normalized = when {
            digits.startsWith("+") -> digits
            digits.startsWith("00") -> "+" + digits.drop(2)
            digits.startsWith("0") -> EGYPT_COUNTRY_CODE + digits.drop(1)
            digits.length == 10 && digits.startsWith("1") -> EGYPT_COUNTRY_CODE + digits
            else -> "+$digits"
        }
        return normalized.takeIf { E164.matches(it) }
    }
}
