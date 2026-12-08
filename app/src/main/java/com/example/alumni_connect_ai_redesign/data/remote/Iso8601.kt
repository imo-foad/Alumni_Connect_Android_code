package com.example.alumni_connect_ai_redesign.data.remote

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * قراءة نصوص ISO-8601 الجاية من الشبكة.
 *
 * استخدمنا `SimpleDateFormat` مش `java.time` عشان تشتغل على أي minSdk من غير
 * desugaring. الناتج مللي ثانية UTC، والتحويل لنوع الدومين بيحصل في الـ mapper.
 */
object Iso8601 {

    private val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd"
    )

    /** بيرجّع المللي ثانية، أو null لو النص مش بصيغة معروفة. */
    fun parseMillisOrNull(value: String): Long? {
        patterns.forEach { pattern ->
            val format = SimpleDateFormat(pattern, Locale.US)
            format.isLenient = false
            format.timeZone = TimeZone.getTimeZone("UTC")
            try {
                return format.parse(value)?.time
            } catch (_: ParseException) {
                // جرّب الصيغة اللي بعدها
            }
        }
        return null
    }

    /** نفس القراءة بس بترمي [TransportFailure] لو النص تالف. */
    fun parseMillis(value: String): Long =
        parseMillisOrNull(value) ?: throw TransportFailure(TransportError.Parse)

    /** كتابة مللي ثانية بصيغة ISO-8601 زي ما الباك إند هيرجّعها. */
    fun format(millis: Long): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(java.util.Date(millis))
    }
}
