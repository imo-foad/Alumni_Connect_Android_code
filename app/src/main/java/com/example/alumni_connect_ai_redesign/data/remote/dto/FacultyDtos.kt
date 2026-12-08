package com.example.alumni_connect_ai_redesign.data.remote.dto

/**
 * سجل عضو هيئة التدريس زي ما الباك إند بيبعته.
 *
 * [academic_title] كود إنجليزي (`professor`، `assistant_professor`، …)،
 * والتحويل لأسماء العرض في طبقة العرض.
 */
data class FacultyProfileDto(
    val display_name: String,
    val initial: String,
    val department: String,
    val specialization: String,
    val academic_title: String,
    val college: String,
    val degree: String,
    val hired_year: Int
)

/** مشروع تخرج في الشبكة. */
data class FacultyProjectDto(
    val id: String,
    val title: String,
    val students: List<String>,
    val term: String,
    val status: String,
    val progress_percent: Int
)

/** صفحة مشاريع — نفس المؤشر المستخدم في باقي القوائم. */
data class FacultyProjectsPageDto(
    val items: List<FacultyProjectDto>,
    val has_more: Boolean,
    val next_cursor: String?
)
