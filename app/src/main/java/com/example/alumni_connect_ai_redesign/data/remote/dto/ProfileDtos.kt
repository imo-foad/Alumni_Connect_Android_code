package com.example.alumni_connect_ai_redesign.data.remote.dto

/**
 * أشكال الشبكة للملف الشخصي.
 *
 * القيم النصية للحالات بتوصل زي ما السيرفر بيكتبها (snake_case) وبتتحوّل في
 * الـ mapper. مفيش أي نوع دومين هنا، ومفيش أي تنسيق عرض.
 */
data class GraduateProfileDto(
    val id: String,
    val full_name: String,
    val initial: String,
    val department: String,
    val graduation_year: Int,
    val verified: Boolean,
    val photo_visible: Boolean,
    val cv_count: Int,
    val skills_preview: List<String>
)

data class AcademicInfoDto(
    val college: String,
    val department: String,
    val major: String,
    val graduation_year: Int,
    val degree: String
)

data class ProfessionalProfileDto(
    val academic: AcademicInfoDto,
    val employment_status: String,
    val location: String,
    val work_modes: List<String>
)

data class SkillDto(
    val id: String,
    val name: String,
    val level: String,
    val years: Int
)

data class CareerEntryDto(
    val id: String,
    val title: String,
    val organization: String,
    val start_year: Int,
    val end_year: Int?
)

data class CareerHistoryDto(
    val current: CareerEntryDto?,
    val entries: List<CareerEntryDto>,
    val employment_status: String
)

/** صفحة من الشبكة: العناصر + هل فيه صفحة تانية + المؤشر اللي بعدها. */
data class PageDto<T>(
    val items: List<T>,
    val has_more: Boolean = false,
    val next_cursor: String? = null
)
