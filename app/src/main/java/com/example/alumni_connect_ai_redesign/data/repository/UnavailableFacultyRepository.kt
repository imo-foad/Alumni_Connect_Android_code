package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository

/**
 * يمنع عرض بيانات وهمية إذا لم تُضبط بيانات اتصال Supabase في نسخة التطبيق.
 * عند تهيئة الاتصال، AppContainer يستخدم RealFacultyRepository مباشرة.
 */
class UnavailableFacultyRepository : FacultyRepository {
    override suspend fun loadProfile(): AppResult<FacultyProfile> =
        AppResult.Failure(AppError.ServerUnavailable)

    override suspend fun loadProjects(page: PageRequest): AppResult<Page<FacultyProject>> =
        AppResult.Failure(AppError.ServerUnavailable)

    override suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>> =
        AppResult.Failure(AppError.ServerUnavailable)
}
