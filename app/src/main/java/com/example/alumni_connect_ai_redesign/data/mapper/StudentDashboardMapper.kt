package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.dto.StudentDashboardDto
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard

/** التحويل من شكل الشبكة للوحة الطالب. */
object StudentDashboardMapper {

    fun toDomain(dto: StudentDashboardDto): StudentDashboard = StudentDashboard(
        displayName = dto.display_name,
        department = dto.department,
        initial = dto.initial,
        newOpportunities = dto.new_opportunities,
        trainingRegistrations = dto.training_registrations,
        careerToolsLocked = dto.career_tools_locked
    )
}
