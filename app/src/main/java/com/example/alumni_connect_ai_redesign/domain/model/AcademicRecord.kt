package com.example.alumni_connect_ai_redesign.domain.model

/** المسار الأكاديمي زي ما التصميم بيعرضه (علمي / أدبي). */
enum class AcademicTrack { SCIENTIFIC, LITERARY }

/** المستوى الدراسي — أربع سنوات في التصميم. */
enum class AcademicLevel { FIRST, SECOND, THIRD, FOURTH }

/**
 * المعلومات الأكاديمية (الإطار ٣٤) — للقراءة فقط.
 *
 * مش نفس [AcademicInfo] اللي في الملف المهني: ده سجل مستقل فيه المسار
 * والمستوى والمعدل التراكمي، وذاك ملخّص تعريفي. [gpa] و[gpaScale] أرقام مش
 * نصوص عشان التنسيق يفضل في طبقة العرض، و[department] و[major] نصوص جاية من
 * الباك إند لأنها أسماء أقسام المعهد نفسه.
 */
data class AcademicRecord(
    val department: String,
    val major: String,
    val track: AcademicTrack,
    val level: AcademicLevel,
    val gpa: Double,
    val gpaScale: Double,
    /**
     * اسم المسار زي ما هو في السجل الحقيقي ("Software Engineering" مثلاً).
     * null = مفيش سجل حقيقي، والشاشة بتعرض [track] المترجم.
     */
    val trackName: String? = null,
    /** رقم المستوى زي ما هو في السجل الحقيقي (١-٥). null = استخدم [level]. */
    val levelNumber: Int? = null
)
