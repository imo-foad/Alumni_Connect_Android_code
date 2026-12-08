package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.ProfileMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicInfoDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerHistoryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.GraduateProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PageDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProfessionalProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDto
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحويل الملف الشخصي — أكتر mapper فيه تفريعات، وكل تفريعة ليها حالة. */
class ProfileMapperTest {

    private val feature = "ProfileMapper"

    @Test
    fun headerMapsIncludingHiddenPhoto() {
        val profile = ProfileMapper.toDomain(
            GraduateProfileDto(
                id = "g-1",
                full_name = "محمد فؤاد",
                initial = "م",
                department = "نظم المعلومات",
                graduation_year = 2026,
                verified = true,
                photo_visible = false,
                cv_count = 2,
                skills_preview = listOf("Kotlin", "SQL")
            )
        )
        TerminalReport.expectEquals(feature, "محمد فؤاد", profile.fullName)
        TerminalReport.expectTrue(feature, !profile.photoVisible, "photo_visible = false must hide the photo")
        TerminalReport.expectEquals(feature, 2, profile.cvCount)
        TerminalReport.step(feature, "GraduateProfileDto -> GraduateProfile")
    }

    @Test
    fun academicInfoMaps() {
        val info = ProfileMapper.toDomain(
            AcademicInfoDto(
                college = "معهد مصر العالي للتجارة والحاسبات بالمنصورة",
                department = "نظم المعلومات",
                major = "نظم معلومات",
                graduation_year = 2026,
                degree = "بكالوريوس"
            )
        )
        TerminalReport.expectEquals(feature, "نظم معلومات", info.major)
        TerminalReport.step(feature, "AcademicInfoDto -> AcademicInfo")
    }

    @Test
    fun professionalProfileMapsStatusAndModes() {
        val professional = ProfileMapper.toDomain(
            ProfessionalProfileDto(
                academic = AcademicInfoDto(
                    college = "المعهد",
                    department = "نظم المعلومات",
                    major = "نظم معلومات",
                    graduation_year = 2026,
                    degree = "بكالوريوس"
                ),
                employment_status = "student",
                location = "المنصورة",
                work_modes = listOf("onsite", "hybrid")
            )
        )
        TerminalReport.expectEquals(feature, EmploymentStatus.STUDENT, professional.employmentStatus)
        TerminalReport.expectEquals(feature, 2, professional.workModes.size)
        TerminalReport.expectTrue(feature, WorkMode.ONSITE in professional.workModes, "onsite must map")
        TerminalReport.step(feature, "ProfessionalProfileDto -> ProfessionalProfile")
    }

    @Test
    fun skillAndCareerMap() {
        val skill = ProfileMapper.toDomain(SkillDto("sk-1", "Kotlin", "advanced", 2))
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, skill.level)
        TerminalReport.step(feature, "SkillDto -> Skill")

        val entry = ProfileMapper.toDomain(
            CareerEntryDto(id = "c-1", title = "مهندس", organization = "شركة", start_year = 2026, end_year = null)
        )
        TerminalReport.expectTrue(feature, entry.endYear == null, "an open-ended job must stay null")
        TerminalReport.expectEquals(feature, "ش", entry.initial)
        TerminalReport.step(feature, "CareerEntryDto -> CareerEntry")

        val history = ProfileMapper.toDomain(
            CareerHistoryDto(current = null, entries = listOf(
                CareerEntryDto("c-1", "مهندس", "شركة", 2026, null)
            ), employment_status = "employed")
        )
        TerminalReport.expectEquals(feature, EmploymentStatus.EMPLOYED, history.employmentStatus)
        TerminalReport.expectEquals(feature, 1, history.entries.size)
        TerminalReport.step(feature, "CareerHistoryDto -> CareerHistory")
    }

    @Test
    fun pageTransformKeepsPaging() {
        val page = ProfileMapper.toPage(
            PageDto(
                items = listOf(SkillDto("sk-1", "Kotlin", "beginner", 1)),
                has_more = true,
                next_cursor = "cursor-2"
            )
        ) { ProfileMapper.toDomain(it) }
        TerminalReport.expectEquals(feature, 1, page.items.size)
        TerminalReport.expectTrue(feature, page.hasMore, "has_more must map")
        TerminalReport.expectEquals(feature, "cursor-2", page.nextCursor)
        TerminalReport.step(feature, "toPage")
    }

    @Test
    fun employmentStatusRoundTrips() {
        EmploymentStatus.entries.forEach { status ->
            val code = ProfileMapper.fromEmploymentStatus(status)
            TerminalReport.expectEquals("$feature/$status", status, ProfileMapper.toEmploymentStatus(code))
            TerminalReport.step(feature, "employment status $status")
        }
        TerminalReport.expectEquals(feature, EmploymentStatus.SEEKING, ProfileMapper.toEmploymentStatus("retired"))
        TerminalReport.step(feature, "unknown employment status falls back to SEEKING")
    }

    @Test
    fun workModeRoundTripsAndUnknownIsDropped() {
        WorkMode.entries.forEach { mode ->
            val code = ProfileMapper.fromWorkMode(mode)
            TerminalReport.expectEquals("$feature/$mode", mode, ProfileMapper.toWorkMode(code))
            TerminalReport.step(feature, "work mode $mode")
        }
        TerminalReport.expectTrue(feature, ProfileMapper.toWorkMode("nomad") == null, "an unknown work mode must be null")
        TerminalReport.step(feature, "unknown work mode is null")
    }

    @Test
    fun skillLevelRoundTripsAndUnknownIsIntermediate() {
        SkillLevel.entries.forEach { level ->
            val code = ProfileMapper.fromSkillLevel(level)
            TerminalReport.expectEquals("$feature/$level", level, ProfileMapper.toSkillLevel(code))
            TerminalReport.step(feature, "skill level $level")
        }
        TerminalReport.expectEquals(feature, SkillLevel.INTERMEDIATE, ProfileMapper.toSkillLevel("expert"))
        TerminalReport.step(feature, "unknown skill level falls back to INTERMEDIATE")
    }
}
