package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.AdminDashboard

/** أرقام لوحة الإدارة (٥١). السيرفر هو اللي بيتحقق إن الحساب أدمن قبل ما يرد. */
interface AdminDashboardRepository {
    suspend fun loadDashboard(): AppResult<AdminDashboard>
}
