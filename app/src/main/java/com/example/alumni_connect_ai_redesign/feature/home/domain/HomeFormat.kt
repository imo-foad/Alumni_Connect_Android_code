package com.example.alumni_connect_ai_redesign.feature.home.domain

import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.domain.model.ActivityEntry
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem

/**
 * صياغة شارة "ناقص عنصران" — المستند بيرسم المثنّى العربي ("عنصران")،
 * فالصياغة بتتحدد بعدد العناصر مش بجمع آلي.
 */
enum class MissingStyle { NONE, ONE, TWO, MANY }

/** منطق تنسيق لوحة الخريج — دوال نقية بتتختبر على JVM بدون Android. */
object HomeFormat {

    fun missingStyle(count: Int): MissingStyle = when {
        count <= 0 -> MissingStyle.NONE
        count == 1 -> MissingStyle.ONE
        count == 2 -> MissingStyle.TWO
        else -> MissingStyle.MANY
    }

    /** "مشروع · شهادة" — العناصر الناقصة مفصولة بنقطة وسطية. */
    fun joinMissing(items: List<CompletionItem>, separator: String): String =
        items.joinToString(separator) { it.name }

    /** هل النشاط حصل النهارده؟ */
    fun isToday(entry: ActivityEntry, now: Long): Boolean =
        ArabicDates.isSameDay(entry.submittedAtEpochMillis, now)

    /** هل النشاط حصل أمس؟ */
    fun isYesterday(entry: ActivityEntry, now: Long): Boolean =
        ArabicDates.isYesterday(entry.submittedAtEpochMillis, now)

    /** ساعة النشاط بصيغة المستند: `4:15 م`. */
    fun clock(entry: ActivityEntry): String =
        ArabicDates.clockTime(entry.submittedAtEpochMillis)

    /** تاريخ بصيغة المستند بأرقام لاتينية: `12 نوفمبر 2026`. */
    fun latinDate(epochMillis: Long): String = ArabicDates.latinDate(epochMillis)
}
