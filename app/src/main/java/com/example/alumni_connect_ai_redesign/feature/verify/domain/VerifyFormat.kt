package com.example.alumni_connect_ai_redesign.feature.verify.domain

import java.util.Calendar

/**
 * تنسيق قيم شاشتي تأكيد البريد — دوال نقية بدون Android، فبتتختبر على JVM.
 *
 * استخدمنا [Calendar] مش `java.time` عشان الكود يشتغل على أي minSdk من غير
 * desugaring.
 */
object VerifyFormat {

    /** أسماء الشهور كما في التصميم (شهر ١ = يناير). */
    private val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    /**
     * إخفاء البريد زي التصميم: أول حرف من الجزء المحلي، وبعده أربع نقط،
     * وبعدين `@` والنطاق كامل — `s••••@example.com`.
     */
    fun maskEmail(email: String): String {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        if (at <= 0) return trimmed
        return trimmed.first() + "••••" + trimmed.substring(at)
    }

    /** تاريخ التأكيد بصيغة التصميم: `٣٠ نوفمبر ٢٠٢٦`. */
    fun confirmationDate(epochMillis: Long): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = epochMillis
        val day = arabicDigits(calendar.get(Calendar.DAY_OF_MONTH))
        val month = arabicMonths[calendar.get(Calendar.MONTH)]
        val year = arabicDigits(calendar.get(Calendar.YEAR))
        return "$day $month $year"
    }

    /** تحويل رقم لأرقام عربية-هندية (٠١٢٣٤٥٦٧٨٩) زي بقية النصوص في التصميم. */
    fun arabicDigits(value: Int): String =
        value.toString().map { digit ->
            if (digit in '0'..'9') '٠' + (digit - '0') else digit
        }.joinToString("")
}
