package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.domain.model.Project
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: مشروعين زي ما التصميم بيعرضهم.
 * - [EMPTY]: مفيش مشاريع، عشان تتجرب الحالة الفاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class ProjectScenario { DEFAULT, EMPTY, ERROR }

/** تنفيذ مؤقت للمشاريع — نفس عقد السيرفر، والقايمة في الذاكرة. */
class FakeProjectsRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 350L,
    private val scenario: ProjectScenario = ProjectScenario.DEFAULT
) : ProjectsRepository {

    private var projects: List<Project> = when (scenario) {
        ProjectScenario.EMPTY -> emptyList()
        else -> listOf(
            Project(
                id = "project-1",
                title = "لوحة مبيعات Power BI",
                description = "مشروع تخرج",
                referenceUrl = ""
            ),
            Project(
                id = "project-2",
                title = "تحليل بيانات التسويق",
                description = "مشروع شخصي",
                referenceUrl = ""
            )
        )
    }

    private var counter = 0

    override suspend fun loadProjects(): AppResult<List<Project>> = read { projects }

    override suspend fun addProject(
        title: String,
        description: String,
        referenceUrl: String
    ): AppResult<List<Project>> = write {
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        counter += 1
        projects = listOf(
            Project(
                id = "project-new-" + counter,
                title = title.trim(),
                description = description.trim(),
                referenceUrl = referenceUrl.trim()
            )
        ) + projects
        projects
    }

    override suspend fun deleteProject(id: String): AppResult<List<Project>> = write {
        projects = projects.filterNot { it.id == id }
        projects
    }

    private suspend fun <T> read(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario == ProjectScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }

    private suspend fun <T> write(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario != ProjectScenario.DEFAULT) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }
}
