package com.example.alumni_connect_ai_redesign.domain.model

/** اللقب الأكاديمي لعضو هيئة التدريس (الإطار ٣٨). */
enum class AcademicTitle {
    PROFESSOR,
    ASSOCIATE_PROFESSOR,
    ASSISTANT_PROFESSOR,
    LECTURER,
    ASSISTANT_LECTURER,
    TEACHING_ASSISTANT
}

/**
 * سجل عضو هيئة التدريس.
 *
 * [department] و[specialization] و[academicTitle] هي اللي الإطار ٣٨ بيعرضها في
 * لوحة الهيئة، والباقي بيظهر في شاشة السجل الأكاديمي الكاملة (مش في التصميم).
 */
data class FacultyProfile(
    val displayName: String,
    val initial: String,
    val department: String,
    val specialization: String,
    val academicTitle: AcademicTitle,
    val college: String,
    val degree: String,
    val hiredYear: Int
)

/** حالة مشروع تخرج تحت إشراف عضو هيئة التدريس. */
enum class FacultyProjectStatus { IN_PROGRESS, COMPLETED }

/**
 * مشروع تخرج بيتابعه عضو هيئة التدريس.
 *
 * [progressPercent] رقم من ٠ لـ ١٠٠ بيتعرض كشريط تقدّم، و[term] سطر الوصف
 * ("مشروع تخرج · ٢٠٢٦") جاي من السيرفر لأنه بيتغيّر كل ترم.
 */
data class FacultyProject(
    val id: String,
    val title: String,
    val students: List<String>,
    val term: String,
    val status: FacultyProjectStatus,
    val progressPercent: Int
)
