package com.example.alumni_connect_ai_redesign.domain.model

/**
 * لوحة الطالب (الإطار ٣٧) — المسار المختلف لهوية الطالب.
 *
 * [careerToolsLocked] جاية من السيرفر لأن قاعدة "أدوات الملف المهني مش متاحة
 * لهوية الطالب" سياسة منصة، مش شرط ثابت في الواجهة.
 */
data class StudentDashboard(
    val displayName: String,
    val department: String,
    val initial: String,
    val newOpportunities: Int,
    val trainingRegistrations: Int,
    val careerToolsLocked: Boolean
)
