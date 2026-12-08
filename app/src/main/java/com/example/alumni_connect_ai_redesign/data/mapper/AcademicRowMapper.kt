package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack

/**
 * صف `student_academic_records` (RLS بيرجّع صف المستخدم نفسه بس).
 *
 * السجل الحقيقي مختلف عن بيانات الإطار: `academic_track` اسم برنامج
 * ("Software Engineering") و`academic_level` رقم من ١ لـ ٥، مش "علمي/أدبي"
 * و"أولى..رابعة". عشان كده القيم الحقيقية بتتمرّر زي ما هي في
 * [AcademicRecord.trackName] و[AcademicRecord.levelNumber]، والشاشة بتعرضهم
 * بدل الأسماء المترجمة.
 *
 * الـ enum بيفضل موجود عشان العقد ما يتغيّرش، وقيمته مش بتتعرض في الوضع
 * الحقيقي: كل برامج السجل الحالية هندسة/حاسبات فبتتحسب SCIENTIFIC، والمستوى
 * اللي فوق الرابعة بياخد FOURTH كأعلى قيمة في الـ enum.
 */
object AcademicRowMapper {

    const val SELECT = "department,major,academic_track,academic_level,gpa,gpa_scale"

    fun record(row: Map<String, Any?>): AcademicRecord? {
        val department = AppRows.text(row, "department") ?: return null
        val major = AppRows.text(row, "major") ?: return null
        val levelNumber = (AppRows.number(row, "academic_level") ?: return null).toInt()
        val gpa = (row["gpa"] as? Number)?.toDouble() ?: return null
        val gpaScale = (row["gpa_scale"] as? Number)?.toDouble() ?: DEFAULT_GPA_SCALE
        return AcademicRecord(
            department = department,
            major = major,
            track = AcademicTrack.SCIENTIFIC,
            level = levelOf(levelNumber),
            gpa = gpa,
            gpaScale = gpaScale,
            trackName = AppRows.text(row, "academic_track"),
            levelNumber = levelNumber
        )
    }

    private fun levelOf(number: Int): AcademicLevel = when (number) {
        1 -> AcademicLevel.FIRST
        2 -> AcademicLevel.SECOND
        3 -> AcademicLevel.THIRD
        else -> AcademicLevel.FOURTH
    }

    /** السجل بيقول `gpa_scale = 4.0` صراحةً؛ القيمة دي احتياطي لو العمود ناقص. */
    private const val DEFAULT_GPA_SCALE = 4.0
}
