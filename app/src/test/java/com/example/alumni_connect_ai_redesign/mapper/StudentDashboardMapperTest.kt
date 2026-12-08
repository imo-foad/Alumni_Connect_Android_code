package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.StudentDashboardMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.StudentDashboardDto
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحويل لوحة الطالب — كل حقل بيعدّي زي ما هو. */
class StudentDashboardMapperTest {

    private val feature = "StudentDashboardMapper"

    @Test
    fun everyFieldMaps() {
        val dashboard = StudentDashboardMapper.toDomain(
            StudentDashboardDto(
                display_name = "محمد فؤاد",
                department = "نظم المعلومات",
                initial = "م",
                new_opportunities = 7,
                training_registrations = 2,
                career_tools_locked = true
            )
        )
        TerminalReport.expectEquals(feature, "محمد فؤاد", dashboard.displayName)
        TerminalReport.expectEquals(feature, "نظم المعلومات", dashboard.department)
        TerminalReport.expectEquals(feature, "م", dashboard.initial)
        TerminalReport.expectEquals(feature, 7, dashboard.newOpportunities)
        TerminalReport.expectEquals(feature, 2, dashboard.trainingRegistrations)
        TerminalReport.expectTrue(feature, dashboard.careerToolsLocked, "career_tools_locked must map")
        TerminalReport.step(feature, "StudentDashboardDto -> StudentDashboard")
    }
}
