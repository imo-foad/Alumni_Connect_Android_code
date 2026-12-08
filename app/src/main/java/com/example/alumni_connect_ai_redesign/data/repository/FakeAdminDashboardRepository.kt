package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AdminDashboardDto
import com.example.alumni_connect_ai_redesign.domain.model.AdminDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository
import kotlinx.coroutines.delay

/** أرقام إطار ٥١: ٣ شركات، ٥ بلاغات، ٢ طلبات حذف، ٤ وظائف منصة. */
class FakeAdminDashboardRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT
) : AdminDashboardRepository {

    override suspend fun loadDashboard(): AppResult<AdminDashboard> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfAdminError(scenario)
        val dto = if (scenario == AdminScenario.EMPTY) {
            AdminDashboardDto(0, 0, 0, 0)
        } else {
            AdminDashboardDto(companies_to_review = 3, open_reports = 5, deletion_requests = 2, platform_jobs = 4)
        }
        AdminMapper.toDomain(dto)
    }
}
