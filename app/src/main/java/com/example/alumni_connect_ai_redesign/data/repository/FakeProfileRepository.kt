package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.mapper.ProfileMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicInfoDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerHistoryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.GraduateProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProfessionalProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDto
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: الإطارات ٢٨ و٣٠ و٣١ و٣٢ و٣٣ زي ما هي.
 * - [HIDDEN_PHOTO]: الإطار ٢٩ (الصورة مخفية + اللافتة).
 * - [EMPTY]: مفيش مهارات ولا سجل وظيفي ولا إنجازات ولا اقتراح.
 * - [ERROR]: فشل شبكة في كل نداء.
 */
enum class ProfileScenario { DEFAULT, HIDDEN_PHOTO, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للملف الشخصي.
 *
 * بيحمل الحالة في الذاكرة كـ DTOs وبيعدّي كل رد على [ProfileMapper]، فأي تغيير
 * في شكل الشبكة بيقف عند الـ mapper. كل أمر كتابة بيرجّع الحالة الجديدة كاملة.
 */
class FakeProfileRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 420L,
    private val scenario: ProfileScenario = ProfileScenario.DEFAULT
) : ProfileRepository {

    private var profile: GraduateProfileDto = GraduateProfileDto(
        id = "grad-1",
        full_name = "سارة محمود",
        initial = "س",
        department = "نظم المعلومات",
        graduation_year = 2025,
        verified = true,
        photo_visible = scenario != ProfileScenario.HIDDEN_PHOTO,
        cv_count = 2,
        skills_preview = listOf("SQL", "Power BI", "Excel")
    )

    private val academic = AcademicInfoDto(
        college = "التجارة وإدارة الأعمال",
        department = "نظم المعلومات",
        major = "تحليل البيانات",
        graduation_year = 2025,
        degree = "بكالوريوس"
    )

    private var professional = ProfessionalProfileDto(
        academic = academic,
        employment_status = "seeking",
        location = "القاهرة، مصر",
        work_modes = listOf("onsite", "hybrid")
    )

    private var skills: List<SkillDto> = if (scenario == ProfileScenario.EMPTY) {
        emptyList()
    } else {
        listOf(
            SkillDto(id = "sk-1", name = "SQL", level = "advanced", years = 2),
            SkillDto(id = "sk-2", name = "Power BI", level = "intermediate", years = 1),
            SkillDto(id = "sk-3", name = "Excel", level = "advanced", years = 3)
        )
    }

    private var career = CareerHistoryDto(
        current = null,
        entries = if (scenario == ProfileScenario.EMPTY) {
            emptyList()
        } else {
            listOf(
                CareerEntryDto(
                    id = "cr-1",
                    title = "Data Intern",
                    organization = "Nile Analytics",
                    start_year = 2025,
                    end_year = 2026
                ),
                CareerEntryDto(
                    id = "cr-2",
                    title = "Excel Reporting Assistant",
                    organization = "جهة تدريب",
                    start_year = 2024,
                    end_year = 2025
                )
            )
        },
        employment_status = "seeking"
    )

    private var sequence = 100

    private fun nextId(prefix: String): String {
        sequence += 1
        return "$prefix-$sequence"
    }

    private fun failIfNeeded() {
        if (scenario == ProfileScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
    }

    override suspend fun loadProfile(): AppResult<GraduateProfile> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        ProfileMapper.toDomain(profile)
    }

    override suspend fun loadProfessional(): AppResult<ProfessionalProfile> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        ProfileMapper.toDomain(professional)
    }

    override suspend fun saveProfessional(
        employmentStatus: EmploymentStatus,
        location: String,
        workModes: Set<WorkMode>
    ): AppResult<ProfessionalProfile> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (location.isBlank()) throw TransportFailure(TransportError.Validation("blank_location"))
        if (workModes.isEmpty()) throw TransportFailure(TransportError.Validation("no_work_mode"))

        professional = professional.copy(
            employment_status = ProfileMapper.fromEmploymentStatus(employmentStatus),
            location = location.trim(),
            work_modes = workModes.map { ProfileMapper.fromWorkMode(it) }
        )
        ProfileMapper.toDomain(professional)
    }

    override suspend fun loadSkills(request: PageRequest): AppResult<Page<Skill>> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()
            PageDto(items = skills).let { ProfileMapper.toPage(it) { dto -> ProfileMapper.toDomain(dto) } }
        }

    override suspend fun addSkill(
        name: String,
        level: SkillLevel,
        years: Int
    ): AppResult<List<Skill>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (name.isBlank()) throw TransportFailure(TransportError.Validation("blank_name"))
        if (years < 0 || years > 60) throw TransportFailure(TransportError.Validation("bad_years"))

        val created = SkillDto(
            id = nextId("sk"),
            name = name.trim(),
            level = ProfileMapper.fromSkillLevel(level),
            years = years
        )
        skills = skills + created
        syncSkillsPreview()
        skills.map { ProfileMapper.toDomain(it) }
    }

    override suspend fun updateSkill(
        skillId: String,
        name: String,
        level: SkillLevel,
        years: Int
    ): AppResult<List<Skill>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (name.isBlank()) throw TransportFailure(TransportError.Validation("blank_name"))
        if (years < 0 || years > 60) throw TransportFailure(TransportError.Validation("bad_years"))

        val existing = skills.firstOrNull { it.id == skillId }
            ?: throw TransportFailure(TransportError.NotFound())
        skills = skills.map {
            if (it.id == skillId) {
                existing.copy(
                    name = name.trim(),
                    level = ProfileMapper.fromSkillLevel(level),
                    years = years
                )
            } else {
                it
            }
        }
        syncSkillsPreview()
        skills.map { ProfileMapper.toDomain(it) }
    }

    override suspend fun deleteSkill(skillId: String): AppResult<List<Skill>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (skills.none { it.id == skillId }) throw TransportFailure(TransportError.NotFound())
        skills = skills.filterNot { it.id == skillId }
        syncSkillsPreview()
        skills.map { ProfileMapper.toDomain(it) }
    }

    override suspend fun loadCareer(): AppResult<CareerHistory> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        ProfileMapper.toDomain(career)
    }

    override suspend fun setCurrentJob(
        title: String,
        organization: String,
        startYear: Int
    ): AppResult<CareerHistory> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        if (organization.isBlank()) throw TransportFailure(TransportError.Validation("blank_org"))
        if (startYear < 1950 || startYear > 2100) {
            throw TransportFailure(TransportError.Validation("bad_year"))
        }

        // زي اللافتة في ٣٢: الحالية القديمة بتتحوّل سطر في السجل، والجديدة
        // بتبقى هي الحالية.
        val previous = career.current
        val carried = if (previous != null) {
            listOf(previous.copy(end_year = startYear)) + career.entries
        } else {
            career.entries
        }
        val created = CareerEntryDto(
            id = nextId("cr"),
            title = title.trim(),
            organization = organization.trim(),
            start_year = startYear,
            end_year = null
        )
        career = career.copy(
            current = created,
            entries = carried,
            employment_status = "employed"
        )
        professional = professional.copy(employment_status = "employed")
        ProfileMapper.toDomain(career)
    }

    override suspend fun addPastRole(
        title: String,
        organization: String,
        startYear: Int,
        endYear: Int
    ): AppResult<CareerHistory> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        if (organization.isBlank()) throw TransportFailure(TransportError.Validation("blank_org"))
        if (startYear < 1950 || startYear > 2100 || endYear < 1950 || endYear > 2100) {
            throw TransportFailure(TransportError.Validation("bad_year"))
        }
        if (endYear < startYear) throw TransportFailure(TransportError.Validation("bad_range"))

        val created = CareerEntryDto(
            id = nextId("cr"),
            title = title.trim(),
            organization = organization.trim(),
            start_year = startYear,
            end_year = endYear
        )
        career = career.copy(
            entries = (career.entries + created).sortedByDescending { it.start_year }
        )
        ProfileMapper.toDomain(career)
    }

    /** سطر "SQL · Power BI · Excel" في ٢٨ بيتحدّث مع المهارات. */
    private fun syncSkillsPreview() {
        profile = profile.copy(skills_preview = skills.take(3).map { it.name })
    }
}
