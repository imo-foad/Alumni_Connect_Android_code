package com.example.alumni_connect_ai_redesign.feature.activity.domain

import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import java.util.Calendar

/** شكل "منذ ..." في الإطار ١٤. */
sealed interface SinceStyle {
    data object Today : SinceStyle
    data object Yesterday : SinceStyle
    data class Days(val count: Int) : SinceStyle
    data object Week : SinceStyle
    data class Weeks(val count: Int) : SinceStyle
    data class Months(val count: Int) : SinceStyle
    data class Year(val year: Int) : SinceStyle
}

/**
 * منطق صياغة "منذ" — دالة نقية بتتختبر على JVM بدون Android.
 *
 * المستند بيكتب: "منذ اليوم"، "منذ 3 أيام"، "منذ أسبوع"، وسنة لوحدها
 * للسجلات القديمة ("2024").
 */
object ActivityFormat {

    fun sinceStyle(epochMillis: Long, now: Long): SinceStyle {
        val target = calendar(epochMillis)
        val current = calendar(now)

        if (ArabicDates.isSameDay(epochMillis, now)) return SinceStyle.Today
        if (ArabicDates.isYesterday(epochMillis, now)) return SinceStyle.Yesterday

        val dayMillis = 24L * 60L * 60L * 1000L
        val days = ((current.timeInMillis - target.timeInMillis) / dayMillis).toInt()

        return when {
            target.get(Calendar.YEAR) < current.get(Calendar.YEAR) ->
                SinceStyle.Year(target.get(Calendar.YEAR))

            days in 2..6 -> SinceStyle.Days(days)
            days in 7..13 -> SinceStyle.Week
            days in 14..34 -> SinceStyle.Weeks(days / 7)
            else -> SinceStyle.Months((days / 30).coerceAtLeast(1))
        }
    }

    private fun calendar(epochMillis: Long): Calendar {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = epochMillis
        return calendar
    }
}
