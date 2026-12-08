package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicInfoDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerHistoryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.GraduateProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProfessionalProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDto
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode

/**
 * صفوف الملف الشخصي من PostgREST إلى DTOs الموجودة (بعدها [ProfileMapper] زي ما كان).
 *
 * - `employment_status` في السيرفر: SEEKING | EMPLOYED | FREELANCER | ENTREPRENEUR | POSTGRADUATE
 *   | OTHER | NOT_SPECIFIED. النموذج عنده تلاتة بس: EMPLOYED (و FREELANCER و ENTREPRENEUR)،
 *   STUDENT (= POSTGRADUATE)، وأي حاجة تانية SEEKING. عند الحفظ لو الحالة ما اتغيّرتش
 *   بنسيب القيمة الأصلية بدل ما نبدّل FREELANCER بـ EMPLOYED.
 * - `work_preferences`: مفتاح `work_mode` (نص) أو `work_modes` (قائمة). بنكتب الاتنين
 *   ونسيب باقي المفاتيح (زي `preferred_cities`).
 * - `graduate_skills.level` من ١ لـ ٥: ١-٢ مبتدئ، ٣ متوسط، ٤-٥ متقدم. بنكتب ١ و٣ و٥.
 */
object ProfileRowMapper {
    const val GRADUATE_SELECT =
        "profile_id,college,department,major,graduation_year,degree,employment_status," +
            "location,work_preferences,hidden_fields"
    const val SKILL_SELECT = "skill_id,level,years_experience,skills(canonical_name)"
    const val CAREER_SELECT = "id,company_name,job_title,start_date,end_date,is_current"
    private const val AVATAR_FIELD = "avatar_url"

    fun profile(
        userId: String,
        account: Map<String, Any?>,
        graduate: Map<String, Any?>,
        cvCount: Int,
        skillNames: List<String>
    ): GraduateProfileDto {
        val name = AppRows.text(account, "full_name") ?: ""
        val hidden = MiniJson.asList(graduate["hidden_fields"]).orEmpty().filterIsInstance<String>()
        val hasPhoto = AppRows.text(account, AVATAR_FIELD) != null
        return GraduateProfileDto(
            id = userId,
            full_name = name,
            initial = AppRows.initial(name),
            department = AppRows.text(graduate, "department") ?: "",
            graduation_year = (AppRows.number(graduate, "graduation_year") ?: 0L).toInt(),
            verified = true,
            photo_visible = hasPhoto && AVATAR_FIELD !in hidden,
            cv_count = cvCount,
            skills_preview = skillNames
        )
    }

    fun professional(graduate: Map<String, Any?>): ProfessionalProfileDto = ProfessionalProfileDto(
        academic = AcademicInfoDto(
            college = AppRows.text(graduate, "college") ?: "",
            department = AppRows.text(graduate, "department") ?: "",
            major = AppRows.text(graduate, "major") ?: "",
            graduation_year = (AppRows.number(graduate, "graduation_year") ?: 0L).toInt(),
            degree = AppRows.text(graduate, "degree") ?: ""
        ),
        employment_status = employmentDto(AppRows.text(graduate, "employment_status")),
        location = AppRows.text(graduate, "location") ?: "",
        work_modes = workModes(MiniJson.asObject(graduate["work_preferences"]))
    )

    /** القيمة اللي [ProfileMapper.toEmploymentStatus] بتفهمها. */
    fun employmentDto(raw: String?): String = ProfileMapper.fromEmploymentStatus(employment(raw))

    fun employment(raw: String?): EmploymentStatus = when (raw) {
        "EMPLOYED", "FREELANCER", "ENTREPRENEUR" -> EmploymentStatus.EMPLOYED
        "POSTGRADUATE" -> EmploymentStatus.STUDENT
        else -> EmploymentStatus.SEEKING
    }

    fun employmentToRow(status: EmploymentStatus, currentRaw: String?): String {
        if (employment(currentRaw) == status && currentRaw != null) return currentRaw
        return when (status) {
            EmploymentStatus.EMPLOYED -> "EMPLOYED"
            EmploymentStatus.STUDENT -> "POSTGRADUATE"
            EmploymentStatus.SEEKING -> "SEEKING"
        }
    }

    fun workModes(preferences: Map<String, Any?>?): List<String> {
        if (preferences == null) return emptyList()
        val many = MiniJson.asList(preferences["work_modes"]).orEmpty().filterIsInstance<String>()
        val raw = if (many.isNotEmpty()) many else listOfNotNull(preferences["work_mode"] as? String)
        return raw.map { it.lowercase() }
    }

    fun workPreferences(existing: Map<String, Any?>?, modes: Set<WorkMode>): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        existing?.let { out.putAll(it) }
        out.remove("work_mode")
        out.remove("work_modes")
        val names = WorkMode.entries.filter { it in modes }.map { it.name }
        if (names.isNotEmpty()) out["work_modes"] = names
        if (names.size == 1) out["work_mode"] = names.first()
        return out
    }

    fun skill(row: Map<String, Any?>): SkillDto? {
        val id = AppRows.text(row, "skill_id") ?: return null
        val name = AppRows.text(AppRows.child(row, "skills"), "canonical_name") ?: id
        return SkillDto(
            id = id,
            name = name,
            level = ProfileMapper.fromSkillLevel(levelFromRow(AppRows.number(row, "level"))),
            years = (AppRows.number(row, "years_experience") ?: 0L).toInt()
        )
    }

    fun levelFromRow(value: Long?): SkillLevel = when {
        value == null -> SkillLevel.INTERMEDIATE
        value <= 2L -> SkillLevel.BEGINNER
        value == 3L -> SkillLevel.INTERMEDIATE
        else -> SkillLevel.ADVANCED
    }

    fun levelToRow(level: SkillLevel): Int = when (level) {
        SkillLevel.BEGINNER -> 1
        SkillLevel.INTERMEDIATE -> 3
        SkillLevel.ADVANCED -> 5
    }

    fun career(rows: List<Map<String, Any?>>, employmentRaw: String?): CareerHistoryDto {
        var current: CareerEntryDto? = null
        val past = ArrayList<CareerEntryDto>()
        for (row in rows) {
            val entry = careerEntry(row) ?: continue
            if (AppRows.flag(row, "is_current") == true) {
                if (current == null) current = entry
            } else {
                past.add(entry)
            }
        }
        return CareerHistoryDto(
            current = current,
            entries = past,
            employment_status = employmentDto(employmentRaw)
        )
    }

    private fun careerEntry(row: Map<String, Any?>): CareerEntryDto? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "job_title") ?: return null
        val start = year(AppRows.text(row, "start_date")) ?: return null
        return CareerEntryDto(
            id = id,
            title = title,
            organization = AppRows.text(row, "company_name") ?: "",
            start_year = start,
            end_year = year(AppRows.text(row, "end_date"))
        )
    }

    private fun year(date: String?): Int? = date?.take(4)?.toIntOrNull()
}
