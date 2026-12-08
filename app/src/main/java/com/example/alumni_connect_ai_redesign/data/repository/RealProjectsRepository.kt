package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ProjectRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.Project
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/**
 * المشاريع من Supabase المحلي.
 *
 * - `projects`: الجدول فيه `title` و`description` و`reference_url`، وسياسة
 *   `projects_all` بتسمح بالإدراج والتعديل والحذف لصفوف المستخدم.
 * - الجدول مالوش سنة ولا نوع، فالشاشة بتعرض الوصف أو الرابط تحت العنوان.
 */
class RealProjectsRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : ProjectsRepository {

    override suspend fun loadProjects(): AppResult<List<Project>> = projects()

    override suspend fun addProject(
        title: String,
        description: String,
        referenceUrl: String
    ): AppResult<List<Project>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (title.isBlank()) return AppResult.Failure(AppError.Validation(TITLE_REQUIRED_CODE))
        gateway.insert(
            "rest/v1/projects",
            linkedMapOf(
                "graduate_id" to uid,
                "title" to title.trim(),
                "description" to description.trim().takeIf { it.isNotEmpty() },
                "reference_url" to referenceUrl.trim().takeIf { it.isNotEmpty() }
            )
        ).getOrReturn { return it }
        return projects()
    }

    override suspend fun deleteProject(id: String): AppResult<List<Project>> {
        gateway.remove("rest/v1/projects", mapOf("id" to "eq.$id"))
            .getOrReturn { return it }
        return projects()
    }

    private suspend fun projects(): AppResult<List<Project>> {
        val rows = gateway.rows(
            "rest/v1/projects",
            mapOf("select" to ProjectRowMapper.PROJECT_SELECT, "order" to "created_at.desc")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { ProjectRowMapper.project(it) })
    }

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private companion object {
        const val TITLE_REQUIRED_CODE = "PROJECT_TITLE_REQUIRED"
    }
}
