package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Project

/**
 * عقد المشاريع (تبويب المشاريع من الإطار ٣٣).
 *
 * زي الشهادات: كل أمر كتابة بيرجّع القائمة كاملة بعد التغيير.
 */
interface ProjectsRepository {

    suspend fun loadProjects(): AppResult<List<Project>>

    suspend fun addProject(
        title: String,
        description: String,
        referenceUrl: String
    ): AppResult<List<Project>>

    suspend fun deleteProject(id: String): AppResult<List<Project>>
}
