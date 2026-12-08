package com.example.alumni_connect_ai_redesign.data.remote.dto

/**
 * المعلومات الأكاديمية زي ما الباك إند بيبعتها (الإطار ٣٤).
 *
 * [track] و[level] أكواد إنجليزية (`scientific`، `fourth`)، والتحويل لأسماء
 * العرض بيحصل في طبقة العرض — مش هنا.
 */
data class AcademicRecordDto(
    val department: String,
    val major: String,
    val track: String,
    val level: String,
    val gpa: Double,
    val gpa_scale: Double
)
