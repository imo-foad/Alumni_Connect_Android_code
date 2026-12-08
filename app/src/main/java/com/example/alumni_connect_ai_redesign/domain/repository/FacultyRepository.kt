package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject

/**
 * عقد هيئة التدريس (الإطار ٣٨ + السجل الأكاديمي والمشاريع).
 *
 * القراءة بس للسجل، والمشاريع بصفحات، وأمر واحد بيغيّر حالة: اعتماد إنجاز
 * مشروع، وبيرجّع القائمة المحدّثة كلها.
 */
interface FacultyRepository {

    suspend fun loadProfile(): AppResult<FacultyProfile>

    suspend fun loadProjects(
        page: PageRequest = PageRequest.First
    ): AppResult<Page<FacultyProject>>

    /** اعتماد إنجاز مشروع — بيرجّع كل مشاريع العضو بعد التحديث. */
    suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>>
}
