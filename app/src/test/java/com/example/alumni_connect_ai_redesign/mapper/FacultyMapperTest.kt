package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.FacultyMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProjectDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProjectsPageDto
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTitle
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل هيئة التدريس: اللقب العلمي وحالة المشروع. */
class FacultyMapperTest {

    private val feature = "FacultyMapper"

    @Test
    fun everyAcademicTitleMaps() {
        mapOf(
            "professor" to AcademicTitle.PROFESSOR,
            "associate_professor" to AcademicTitle.ASSOCIATE_PROFESSOR,
            "assistant_professor" to AcademicTitle.ASSISTANT_PROFESSOR,
            "lecturer" to AcademicTitle.LECTURER,
            "assistant_lecturer" to AcademicTitle.ASSISTANT_LECTURER,
            "teaching_assistant" to AcademicTitle.TEACHING_ASSISTANT
        ).forEach { (code, title) ->
            val profile = FacultyMapper.toDomain(profileDto(code))
            TerminalReport.expectEquals("$feature/$code", title, profile.academicTitle)
            TerminalReport.step(feature, "academic_title = $code")
        }
    }

    @Test
    fun unknownAcademicTitleFailsToParse() {
        expectParse(feature, "unknown academic_title") { FacultyMapper.toDomain(profileDto("dean")) }
    }

    @Test
    fun everyProjectStatusMaps() {
        mapOf(
            "in_progress" to FacultyProjectStatus.IN_PROGRESS,
            "completed" to FacultyProjectStatus.COMPLETED
        ).forEach { (code, status) ->
            val project = FacultyMapper.toDomain(projectDto(status = code))
            TerminalReport.expectEquals("$feature/$code", status, project.status)
            TerminalReport.step(feature, "project status = $code")
        }
    }

    @Test
    fun unknownProjectStatusFailsToParse() {
        expectParse(feature, "unknown project status") {
            FacultyMapper.toDomain(projectDto(status = "paused"))
        }
    }

    @Test
    fun pageKeepsPagingFlags() {
        val page = FacultyMapper.toDomain(
            FacultyProjectsPageDto(
                items = listOf(projectDto()),
                has_more = true,
                next_cursor = "cursor-2"
            )
        )
        TerminalReport.expectEquals(feature, 1, page.items.size)
        TerminalReport.expectTrue(feature, page.hasMore, "has_more must map")
        TerminalReport.expectEquals(feature, "cursor-2", page.nextCursor)
        TerminalReport.step(feature, "FacultyProjectsPageDto -> Page")
    }

    private fun profileDto(title: String) = FacultyProfileDto(
        display_name = "د. منى عبد الله",
        initial = "م",
        department = "نظم المعلومات",
        specialization = "تحليل بيانات",
        academic_title = title,
        college = "معهد مصر العالي للتجارة والحاسبات بالمنصورة",
        degree = "دكتوراه",
        hired_year = 2015
    )

    private fun projectDto(status: String = "in_progress") = FacultyProjectDto(
        id = "prj-1",
        title = "لوحة مبيعات",
        students = listOf("أحمد سامي"),
        term = "مشروع تخرج · ٢٠٢٦",
        status = status,
        progress_percent = 65
    )
}
