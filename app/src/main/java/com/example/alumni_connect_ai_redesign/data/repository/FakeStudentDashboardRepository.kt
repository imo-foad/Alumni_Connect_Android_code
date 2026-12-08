package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.StudentDashboardMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.StudentDashboardDto
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: أرقام الإطار ٣٧.
 * - [ERROR]: فشل شبكة.
 */
enum class StudentDashboardScenario { DEFAULT, ERROR }

/**
 * تنفيذ مؤقت للوحة الطالب.
 *
 * الأرقام (٣ فرص جديدة و١ تسجيل تدريب) هي نفسها اللي التصميم بيعرضها، وجاية
 * في الباك إند من عدّ الفرص المنشورة وتسجيلات الطالب.
 */
class FakeStudentDashboardRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: StudentDashboardScenario = StudentDashboardScenario.DEFAULT
) : StudentDashboardRepository {

    override suspend fun loadDashboard(): AppResult<StudentDashboard> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == StudentDashboardScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }

        StudentDashboardMapper.toDomain(
            StudentDashboardDto(
                display_name = "أحمد",
                department = "نظم المعلومات",
                initial = "أ",
                new_opportunities = 3,
                training_registrations = 1,
                career_tools_locked = true
            )
        )
    }
}
