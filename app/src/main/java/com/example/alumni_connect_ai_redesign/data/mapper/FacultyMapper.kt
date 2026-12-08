package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProjectDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProjectsPageDto
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTitle
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus

/** التحويل من شكل الشبكة لهيئة التدريس ومشاريعها. */
object FacultyMapper {

    fun toDomain(dto: FacultyProfileDto): FacultyProfile = FacultyProfile(
        displayName = dto.display_name,
        initial = dto.initial,
        department = dto.department,
        specialization = dto.specialization,
        academicTitle = when (dto.academic_title) {
            "professor" -> AcademicTitle.PROFESSOR
            "associate_professor" -> AcademicTitle.ASSOCIATE_PROFESSOR
            "assistant_professor" -> AcademicTitle.ASSISTANT_PROFESSOR
            "lecturer" -> AcademicTitle.LECTURER
            "assistant_lecturer" -> AcademicTitle.ASSISTANT_LECTURER
            "teaching_assistant" -> AcademicTitle.TEACHING_ASSISTANT
            else -> throw TransportFailure(TransportError.Parse)
        },
        college = dto.college,
        degree = dto.degree,
        hiredYear = dto.hired_year
    )

    fun toDomain(dto: FacultyProjectsPageDto): Page<FacultyProject> = Page(
        items = dto.items.map { toDomain(it) },
        hasMore = dto.has_more,
        nextCursor = dto.next_cursor
    )

    fun toDomain(dto: FacultyProjectDto): FacultyProject = FacultyProject(
        id = dto.id,
        title = dto.title,
        students = dto.students,
        term = dto.term,
        status = when (dto.status) {
            "in_progress" -> FacultyProjectStatus.IN_PROGRESS
            "completed" -> FacultyProjectStatus.COMPLETED
            else -> throw TransportFailure(TransportError.Parse)
        },
        progressPercent = dto.progress_percent
    )
}
