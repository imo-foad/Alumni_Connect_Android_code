package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.mapper.FacultyMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProjectDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.FacultyProjectsPageDto
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: سجل وثلاثة مشاريع (اثنان قيد التنفيذ وواحد مكتمل).
 * - [EMPTY]: مفيش مشاريع — الحالة الفاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class FacultyScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت لهيئة التدريس.
 *
 * بيانات الإطار ٣٨ نفسه للسجل، والمشاريع أمثلة من كارت الإنجازات في التصميم
 * (نفس أسماء المشاريع) عشان اللغة البصرية تفضل موحّدة. اعتماد الإنجاز
 * بيتغيّر في الذاكرة وبيرجّع القائمة كلها زي أي أمر في التطبيق.
 */
class FakeFacultyRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: FacultyScenario = FacultyScenario.DEFAULT
) : FacultyRepository {

    private val profile = FacultyProfileDto(
        display_name = "د. منى",
        initial = "م",
        department = "نظم المعلومات",
        specialization = "قواعد البيانات",
        academic_title = "assistant_professor",
        college = "معهد مصر العالي للتجارة والحاسبات بالمنصورة",
        degree = "دكتوراه",
        hired_year = 2019
    )

    private val projects: MutableList<FacultyProjectDto> =
        if (scenario == FacultyScenario.EMPTY) mutableListOf() else defaultProjects()

    override suspend fun loadProfile(): AppResult<FacultyProfile> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == FacultyScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }

        FacultyMapper.toDomain(profile)
    }

    override suspend fun loadProjects(
        page: PageRequest
    ): AppResult<Page<FacultyProject>> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == FacultyScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }

        val offset = page.cursor?.toIntOrNull() ?: 0
        val end = minOf(offset + page.limit, projects.size)
        val slice = if (offset >= projects.size) {
            emptyList()
        } else {
            projects.subList(offset, end).toList()
        }

        FacultyMapper.toDomain(
            FacultyProjectsPageDto(
                items = slice,
                has_more = end < projects.size,
                next_cursor = if (end < projects.size) end.toString() else null
            )
        )
    }

    override suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>> =
        apiCall(dispatchers) {
            delay(latencyMillis / 2)

            if (scenario == FacultyScenario.ERROR) {
                throw TransportFailure(TransportError.NoConnection)
            }

            val index = projects.indexOfFirst { it.id == projectId }
            if (index < 0) {
                throw TransportFailure(TransportError.NotFound())
            }

            projects[index] = projects[index].copy(status = "completed", progress_percent = 100)
            projects.map { FacultyMapper.toDomain(it) }
        }

    private fun defaultProjects(): MutableList<FacultyProjectDto> = mutableListOf(
        FacultyProjectDto(
            id = "prj-powerbi",
            title = "لوحة مبيعات Power BI",
            students = listOf("أحمد سامي", "مريم حسن"),
            term = "مشروع تخرج · ٢٠٢٦",
            status = "in_progress",
            progress_percent = 65
        ),
        FacultyProjectDto(
            id = "prj-marketing",
            title = "تحليل بيانات التسويق",
            students = listOf("يوسف إبراهيم"),
            term = "مشروع تخرج · ٢٠٢٦",
            status = "in_progress",
            progress_percent = 40
        ),
        FacultyProjectDto(
            id = "prj-recommender",
            title = "نظام توصية المقررات",
            students = listOf("سلمى فتحي", "كريم عادل"),
            term = "مشروع تخرج · ٢٠٢٥",
            status = "completed",
            progress_percent = 100
        )
    )
}
