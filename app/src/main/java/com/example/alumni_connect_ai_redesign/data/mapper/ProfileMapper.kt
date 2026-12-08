package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicInfoDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerHistoryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.GraduateProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProfessionalProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDto
import com.example.alumni_connect_ai_redesign.domain.model.AcademicInfo
import com.example.alumni_connect_ai_redesign.domain.model.CareerEntry
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode

/**
 * ترجمة أشكال الشبكة لأنواع الدومين — المكان الوحيد اللي بيعرف أسماء القيم
 * النصية اللي السيرفر بيبعتها.
 *
 * أي قيمة مش معروفة بترجع لقيمة افتراضية آمنة بدل ما ترمي، عشان ملف فيه حالة
 * جديدة ما يوقفش الشاشة كلها.
 */
object ProfileMapper {

    fun toDomain(dto: GraduateProfileDto): GraduateProfile = GraduateProfile(
        id = dto.id,
        fullName = dto.full_name,
        initial = dto.initial.ifBlank { dto.full_name.trim().take(1) },
        department = dto.department,
        graduationYear = dto.graduation_year,
        verified = dto.verified,
        photoVisible = dto.photo_visible,
        cvCount = dto.cv_count,
        skillsPreview = dto.skills_preview
    )

    fun toDomain(dto: AcademicInfoDto): AcademicInfo = AcademicInfo(
        college = dto.college,
        department = dto.department,
        major = dto.major,
        graduationYear = dto.graduation_year,
        degree = dto.degree
    )

    fun toDomain(dto: ProfessionalProfileDto): ProfessionalProfile = ProfessionalProfile(
        academic = toDomain(dto.academic),
        employmentStatus = toEmploymentStatus(dto.employment_status),
        location = dto.location,
        workModes = dto.work_modes.mapNotNull { toWorkMode(it) }.toSet()
    )

    fun toDomain(dto: SkillDto): Skill = Skill(
        id = dto.id,
        name = dto.name,
        level = toSkillLevel(dto.level),
        years = dto.years
    )

    fun toDomain(dto: CareerEntryDto): CareerEntry = CareerEntry(
        id = dto.id,
        title = dto.title,
        organization = dto.organization,
        startYear = dto.start_year,
        endYear = dto.end_year
    )

    fun toDomain(dto: CareerHistoryDto): CareerHistory = CareerHistory(
        current = dto.current?.let { toDomain(it) },
        entries = dto.entries.map { toDomain(it) },
        employmentStatus = toEmploymentStatus(dto.employment_status)
    )

    fun <D, T> toPage(dto: PageDto<D>, transform: (D) -> T): Page<T> = Page(
        items = dto.items.map(transform),
        hasMore = dto.has_more,
        nextCursor = dto.next_cursor
    )

    fun toEmploymentStatus(value: String): EmploymentStatus = when (value.lowercase()) {
        "employed" -> EmploymentStatus.EMPLOYED
        "student" -> EmploymentStatus.STUDENT
        else -> EmploymentStatus.SEEKING
    }

    fun fromEmploymentStatus(status: EmploymentStatus): String = when (status) {
        EmploymentStatus.EMPLOYED -> "employed"
        EmploymentStatus.STUDENT -> "student"
        EmploymentStatus.SEEKING -> "seeking"
    }

    fun toWorkMode(value: String): WorkMode? = when (value.lowercase()) {
        "onsite" -> WorkMode.ONSITE
        "hybrid" -> WorkMode.HYBRID
        "remote" -> WorkMode.REMOTE
        else -> null
    }

    fun fromWorkMode(mode: WorkMode): String = when (mode) {
        WorkMode.ONSITE -> "onsite"
        WorkMode.HYBRID -> "hybrid"
        WorkMode.REMOTE -> "remote"
    }

    fun toSkillLevel(value: String): SkillLevel = when (value.lowercase()) {
        "beginner" -> SkillLevel.BEGINNER
        "advanced" -> SkillLevel.ADVANCED
        else -> SkillLevel.INTERMEDIATE
    }

    fun fromSkillLevel(level: SkillLevel): String = when (level) {
        SkillLevel.BEGINNER -> "beginner"
        SkillLevel.INTERMEDIATE -> "intermediate"
        SkillLevel.ADVANCED -> "advanced"
    }
}
