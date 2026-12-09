package com.example.alumni_connect_ai_redesign.domain.model

/** الحالة الوظيفية زي ما بتظهر في حقل شاشة ٣٠ وسطر حالة ٣٢. */
enum class EmploymentStatus { SEEKING, EMPLOYED, STUDENT }

/** تفضيلات العمل (شرائح ٣٠) — مجموعة، مش قيمة واحدة. */
enum class WorkMode { ONSITE, HYBRID, REMOTE }

/** مستوى المهارة — التصميم بيعرض "متقدم" و"جيد" فقط، و"مبتدئ" للاكتمال. */
enum class SkillLevel { BEGINNER, INTERMEDIATE, ADVANCED }

/**
 * رأس الملف الشخصي (٢٨ و٢٩).
 *
 * [initial] هو الحرف اللي بيترسم في الصورة الرمزية، و[photoVisible] بيفرّق بين
 * الإطار ٢٨ (الحرف ظاهر) و٢٩ (الصورة مخفية + اللافتة). [cvCount] هو رقم الشارة
 * اللي جنب "سيري الذاتية"، و[skillsPreview] هي أسماء المهارات في سطر المهارات.
 */
data class GraduateProfile(
    val id: String,
    val fullName: String,
    val initial: String,
    val department: String,
    val graduationYear: Int,
    val verified: Boolean,
    val photoVisible: Boolean,
    val cvCount: Int,
    val skillsPreview: List<String>
)

/** البيانات الأكاديمية — للقراءة فقط في ٣٠ (وتتكرر في شاشة ٣٤). */
data class AcademicInfo(
    val college: String,
    val department: String,
    val major: String,
    val graduationYear: Int,
    val degree: String
)

/** الملف المهني (٣٠): الأكاديمي للقراءة + الحالة والموقع والتفضيلات القابلة للتعديل. */
data class ProfessionalProfile(
    val academic: AcademicInfo,
    val employmentStatus: EmploymentStatus,
    val location: String,
    val workModes: Set<WorkMode>
)

/** مهارة واحدة (٣١). */
data class Skill(
    val id: String,
    val name: String,
    val level: SkillLevel,
    val years: Int
)

/**
 * سطر في سجل المسار الوظيفي (٣٢).
 *
 * [endYear] بـ null معناها إن الوظيفة لسه شغالة، وبنكتبها "–الآن".
 */
data class CareerEntry(
    val id: String,
    val title: String,
    val organization: String,
    val startYear: Int,
    val endYear: Int?
) {
    /** الحرف اللي بيترسم في المربع الصغير جنب السطر. */
    val initial: String get() = organization.trim().take(1).ifBlank { "?" }
}

/** المسار الوظيفي: الوظيفة الحالية (أو null) + السجل. */
data class CareerHistory(
    val current: CareerEntry?,
    val entries: List<CareerEntry>,
    val employmentStatus: EmploymentStatus
)

/**
 * ملخص هوية الطالب في «ملفي»: بيانات حقيقية بس (الاسم من `profiles`، والقسم من
 * `student_academic_records`). الطالب مالوش ملف مهني، فمفيش حقول خريج هنا.
 */
data class StudentProfileSummary(
    val fullName: String,
    val initial: String,
    val department: String
)
