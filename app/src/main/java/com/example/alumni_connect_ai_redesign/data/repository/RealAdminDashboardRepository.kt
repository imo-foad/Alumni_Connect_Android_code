package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository

/**
 * أرقام لوحة الإدارة (٥١) من `get_admin_dashboard()` (0048).
 *
 * الـRPC بيرفض الحساب اللي مش أدمن بـADMIN_REQUIRED، والرد صف واحد فيه الأربعة
 * أرقام، فمفيش جمع على العميل ولا قراءات RLS.
 */
class RealAdminDashboardRepository(
    private val gateway: BackendGateway
) : AdminDashboardRepository {

    override suspend fun loadDashboard(): AppResult<AdminDashboard> {
        val row = AdminGate.rows(gateway, DASHBOARD_RPC, linkedMapOf<String, Any?>())
            .getOrReturn { return it }
            .firstOrNull() ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(
            AdminDashboard(
                companiesToReview = count(row, "companies_to_review"),
                openReports = count(row, "open_reports"),
                deletionRequests = count(row, "deletion_requests"),
                platformJobs = count(row, "platform_jobs")
            )
        )
    }

    private fun count(row: Map<String, Any?>, key: String): Int =
        (AppRows.number(row, key) ?: 0L).toInt()

    private companion object {
        const val DASHBOARD_RPC = "get_admin_dashboard"
    }
}
