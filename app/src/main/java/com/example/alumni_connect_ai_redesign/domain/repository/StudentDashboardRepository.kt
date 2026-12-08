package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.StudentDashboard

/** عقد لوحة الطالب (الإطار ٣٧). */
interface StudentDashboardRepository {

    suspend fun loadDashboard(): AppResult<StudentDashboard>
}
