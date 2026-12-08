package com.example.alumni_connect_ai_redesign.data.remote.dto

/** ملف سيرة في الشبكة — الحجم كيلوبايت والتاريخ ISO-8601. */
data class CvFileDto(
    val id: String,
    val file_name: String,
    val size_kb: Int,
    val uploaded_at: String,
    val status: String,
    val parse_state: String? = null,
    val error_code: String? = null
)

/**
 * اقتراح في الشبكة. الحقول المسطحة ([level] و[field_title] و[company] ...) بتتملى من
 * الـ payload بعد دمج التعديل، و[field_title] هو المسمى الوظيفي للخبرة واسم الشهادة/الكورس.
 */
data class CvSuggestionDto(
    val id: String,
    val type: String,
    val title: String,
    val detail: String?,
    val decision: String,
    val level: Int? = null,
    val field_title: String? = null,
    val company: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val is_current: Boolean? = null,
    val issuer: String? = null,
    val issue_date: String? = null
)

/** اقتراحات ملف واحد. */
data class CvSuggestionSetDto(
    val cv_id: String,
    val file_name: String,
    val suggestions: List<CvSuggestionDto>
)
