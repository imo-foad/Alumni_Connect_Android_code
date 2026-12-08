package com.example.alumni_connect_ai_redesign.data.remote

/**
 * PostgREST بيرجّع `2026-12-31T10:00:00.123456+00:00` (ميكروثانية). `Iso8601`
 * بيقرأ مللي ثانية بس، فبنقصّ الكسر لـ ٣ أرقام قبل القراءة.
 */
object PostgresTimestamp {

    private val fraction = Regex("\\.(\\d+)")

    fun parseMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim().replace(' ', 'T')
        val normalized = fraction.replace(text) { match ->
            "." + match.groupValues[1].padEnd(3, '0').take(3)
        }
        return Iso8601.parseMillisOrNull(normalized)
    }
}
