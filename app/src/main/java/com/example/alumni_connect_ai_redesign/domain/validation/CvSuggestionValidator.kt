package com.example.alumni_connect_ai_redesign.domain.validation

import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType

/** أخطاء حقول محرّر الاقتراحات (جولة ٣٤ب). */
enum class CvFieldError {
    TITLE_REQUIRED,
    COMPANY_REQUIRED,
    START_REQUIRED,
    START_INVALID,
    END_REQUIRED,
    END_INVALID,
    END_BEFORE_START,
    ISSUE_DATE_INVALID
}

/**
 * تحقق حقول اقتراحات السيرة — دومين نقي (مفيش android ولا java.time، minSdk 24).
 * نفس قواعد السيرفر في review_cv_suggestions عشان التأكيد مايفشلش بعد التعديل.
 */
object CvSuggestionValidator {
    private val ISO_DATE = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    /** trim + تحويل الأرقام العربية (٠-٩) لإنجليزية + الفاضي لـ null. */
    fun normalize(fields: CvSuggestionFields): CvSuggestionFields = CvSuggestionFields(
        level = fields.level,
        title = clean(fields.title),
        company = clean(fields.company),
        startDate = clean(fields.startDate),
        endDate = clean(fields.endDate),
        isCurrent = fields.isCurrent,
        issuer = clean(fields.issuer),
        issueDate = clean(fields.issueDate)
    )

    /** تعديل من غير أي قيمة (لا مستوى ولا نص) — مرفوض قبل أي نداء شبكة. */
    fun hasNoValues(fields: CvSuggestionFields): Boolean =
        fields.level == null &&
            listOf(fields.title, fields.company, fields.startDate, fields.endDate, fields.issuer, fields.issueDate)
                .all { it.isNullOrBlank() }

    fun validate(type: CvSuggestionType, fields: CvSuggestionFields): Set<CvFieldError> {
        val errors = LinkedHashSet<CvFieldError>()
        when (type) {
            CvSuggestionType.SKILL -> Unit
            CvSuggestionType.EXPERIENCE -> {
                if (fields.title.isNullOrBlank()) errors += CvFieldError.TITLE_REQUIRED
                if (fields.company.isNullOrBlank()) errors += CvFieldError.COMPANY_REQUIRED
                val start = fields.startDate
                if (start.isNullOrBlank()) {
                    errors += CvFieldError.START_REQUIRED
                } else if (!isValidDate(start)) {
                    errors += CvFieldError.START_INVALID
                }
                if (!fields.isCurrent) {
                    val end = fields.endDate
                    if (end.isNullOrBlank()) {
                        errors += CvFieldError.END_REQUIRED
                    } else if (!isValidDate(end)) {
                        errors += CvFieldError.END_INVALID
                    } else if (!start.isNullOrBlank() && isValidDate(start) && end < start) {
                        errors += CvFieldError.END_BEFORE_START
                    }
                }
            }
            CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE -> {
                if (fields.title.isNullOrBlank()) errors += CvFieldError.TITLE_REQUIRED
                val issue = fields.issueDate
                if (!issue.isNullOrBlank() && !isValidDate(issue)) {
                    errors += CvFieldError.ISSUE_DATE_INVALID
                }
            }
        }
        return errors
    }

    private fun clean(value: String?): String? {
        val mapped = value?.trim()?.map { ch ->
            if (ch in '٠'..'٩') '0' + (ch - '٠') else ch
        }?.joinToString("")
        return mapped?.takeIf { it.isNotEmpty() }
    }

    /** YYYY-MM-DD بقواعد التقويم الحقيقية (شهور وكبيسة) من غير java.time. */
    private fun isValidDate(value: String): Boolean {
        if (!ISO_DATE.matches(value)) return false
        val year = value.substring(0, 4).toIntOrNull() ?: return false
        val month = value.substring(5, 7).toIntOrNull() ?: return false
        val day = value.substring(8, 10).toIntOrNull() ?: return false
        if (month !in 1..12 || day < 1) return false
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        val daysInMonth = when (month) {
            2 -> if (leap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day <= daysInMonth
    }
}
