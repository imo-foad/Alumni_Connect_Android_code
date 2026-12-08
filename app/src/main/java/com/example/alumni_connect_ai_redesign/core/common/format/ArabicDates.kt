package com.example.alumni_connect_ai_redesign.core.common.format

import java.util.Calendar

/**
 * تنسيق التواريخ والأوقات زي مستند التصميم — دوال نقية بدون Android.
 *
 * ملاحظة مقصودة: المستند نفسه بيخلط بين الأرقام العربية-الهندية (شاشة ٠٦:
 * `٣٠ نوفمبر ٢٠٢٦`) والأرقام اللاتينية (شاشة ٠٨: `12 نوفمبر 2026`،
 * وشاشة ٠٧: `4:15 م`). كل دالة هنا بتعمل الشكل اللي الشاشة بتستخدمه.
 *
 * استخدمنا [Calendar] مش `java.time` عشان الكود يشتغل على أي minSdk من غير
 * desugaring.
 */
object ArabicDates {

    private val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    /** تحويل رقم لأرقام عربية-هندية (٠١٢٣٤٥٦٧٨٩). */
    fun arabicDigits(value: Int): String =
        value.toString().map { digit ->
            if (digit in '0'..'9') '٠' + (digit - '0') else digit
        }.joinToString("")

    /** تاريخ بأرقام عربية-هندية: `٣٠ نوفمبر ٢٠٢٦`. */
    fun arabicDate(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        return "${arabicDigits(calendar.get(Calendar.DAY_OF_MONTH))} " +
            "${months[calendar.get(Calendar.MONTH)]} " +
            arabicDigits(calendar.get(Calendar.YEAR))
    }

    /** تاريخ بأرقام لاتينية: `12 نوفمبر 2026`. */
    fun latinDate(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        return "${calendar.get(Calendar.DAY_OF_MONTH)} " +
            "${months[calendar.get(Calendar.MONTH)]} " +
            calendar.get(Calendar.YEAR)
    }

    /** يوم وشهر عربي بدون سنة زي "5 يناير" (كارت "تعلّم مقترح" في ٢٠). */
    fun latinDayArabicMonth(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        return "${calendar.get(Calendar.DAY_OF_MONTH)} ${months[calendar.get(Calendar.MONTH)]}"
    }

    /** الساعة بصيغة المستند: `4:15 م` (أرقام لاتينية و١٢ ساعة). */
    fun clockTime(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val minute = calendar.get(Calendar.MINUTE).toString().padStart(2, '0')
        val suffix = if (hour24 < 12) "ص" else "م"
        return "$hour12:$minute $suffix"
    }

    /** هل اليومين نفس اليوم؟ (بيتستخدم في "اليوم"/"أمس"). */
    fun isSameDay(first: Long, second: Long): Boolean {
        val a = calendarFor(first)
        val b = calendarFor(second)
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    /** هل [epochMillis] كان أمس بالنسبة لـ [now]؟ */
    fun isYesterday(epochMillis: Long, now: Long): Boolean {
        val yesterday = Calendar.getInstance()
        yesterday.timeInMillis = now
        yesterday.add(Calendar.DAY_OF_YEAR, -1)
        return isSameDay(epochMillis, yesterday.timeInMillis)
    }

    /** أسماء الشهور الإنجليزية المختصرة زي المستند: `30 DEC`. */
    private val shortMonths = listOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
    )

    /** موعد نهائي مختصر: `30 DEC` (بأرقام لاتينية زي المستند). */
    fun deadlineShort(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        return "${calendar.get(Calendar.DAY_OF_MONTH)} " +
            shortMonths[calendar.get(Calendar.MONTH)]
    }

    /** موعد نهائي كامل: `30 DEC 2026`. */
    fun deadlineFull(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        return deadlineShort(epochMillis) + " " + calendar.get(Calendar.YEAR)
    }

    /**
     * موعد نهائي كامل بصفر بادئ زي شاشتَي ١٥ و١٦: `05 JAN 2027`.
     *
     * المستند بيكتب اليوم بخانتين هناك (`05 JAN 2027`) بينما [deadlineFull]
     * بيكتبه من غير صفر (`30 DEC 2026`) — الشكلين مقصودين.
     */
    fun deadlineFullPadded(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$day ${shortMonths[calendar.get(Calendar.MONTH)]} ${calendar.get(Calendar.YEAR)}"
    }

    /** وقت سطر السجل: `25 NOV 2026 · 4:15 PM` (لاتيني زي المستند). */
    fun timelineStamp(epochMillis: Long): String {
        val calendar = calendarFor(epochMillis)
        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val minute = calendar.get(Calendar.MINUTE).toString().padStart(2, '0')
        val suffix = if (hour24 < 12) "AM" else "PM"
        return "${calendar.get(Calendar.DAY_OF_MONTH)} " +
            "${shortMonths[calendar.get(Calendar.MONTH)]} " +
            "${calendar.get(Calendar.YEAR)} · $hour12:$minute $suffix"
    }

    /** عدد الأيام الكاملة بين النهارده و[epochMillis] (سالب لو فات). */
    fun daysUntil(epochMillis: Long, now: Long = System.currentTimeMillis()): Int {
        val target = calendarFor(epochMillis)
        val today = calendarFor(now)
        target.set(Calendar.HOUR_OF_DAY, 0)
        target.set(Calendar.MINUTE, 0)
        target.set(Calendar.SECOND, 0)
        target.set(Calendar.MILLISECOND, 0)
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)
        val dayMillis = 24L * 60L * 60L * 1000L
        return ((target.timeInMillis - today.timeInMillis) / dayMillis).toInt()
    }

    private fun calendarFor(epochMillis: Long): Calendar {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = epochMillis
        return calendar
    }
}
