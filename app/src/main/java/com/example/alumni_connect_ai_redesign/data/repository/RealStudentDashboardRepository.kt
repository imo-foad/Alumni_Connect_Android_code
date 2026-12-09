package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.StudentDashboardMapper
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.dto.StudentDashboardDto
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository

/**
 * لوحة الطالب (f29) من `rpc/get_my_student_dashboard` — نفس الدالة اللي في
 * migration 0052 في ملف الباك إند.
 *
 * الأرقام كلها من السيرفر: عدد الفرص المفتوحة، وتسجيلات البرامج الفعالة،
 * وقفل أدوات الملف المهني (سياسة منصة، مش شرط في الواجهة).
 */
class RealStudentDashboardRepository(
    private val gateway: BackendGateway
) : StudentDashboardRepository {

    override suspend fun loadDashboard(): AppResult<StudentDashboard> {
        // rpcJson بيرجع AppResult أصلاً (جواه apiCall)، فمفيش لازمة نغلّفه تاني.
        val raw = when (val result = gateway.rpcJson(DASHBOARD_RPC, emptyMap())) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }

        val row = MiniJson.asObject(raw) ?: return AppResult.Failure(AppError.MalformedResponse)

        return AppResult.Success(
            StudentDashboardMapper.toDomain(
                StudentDashboardDto(
                    display_name = row.text("display_name"),
                    department = row.text("department"),
                    initial = row.text("initial"),
                    new_opportunities = row.int("new_opportunities"),
                    training_registrations = row.int("training_registrations"),
                    career_tools_locked = row.flag("career_tools_locked")
                )
            )
        )
    }

    private fun Map<String, Any?>.text(key: String): String = (this[key] as? String).orEmpty()

    private fun Map<String, Any?>.int(key: String): Int = when (val value = this[key]) {
        is Number -> value.toInt()
        is String -> value.toIntOrNull() ?: 0
        else -> 0
    }

    private fun Map<String, Any?>.flag(key: String): Boolean = when (val value = this[key]) {
        is Boolean -> value
        is String -> value.equals("true", ignoreCase = true)
        else -> false
    }

    private companion object {
        const val DASHBOARD_RPC = "get_my_student_dashboard"
    }
}
