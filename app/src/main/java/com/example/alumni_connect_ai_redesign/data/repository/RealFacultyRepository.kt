package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTitle
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository

/**
 * هيئة التدريس من الباك إند الحقيقي.
 *
 * السجل: profiles.full_name + صف faculty_academic_records بتاع المستخدم نفسه
 * (RLS بيرجّع صفّه بس). الجدول فيه department و specialization و academic_title
 * وبس، مفيش كلية ولا درجة ولا سنة تعيين، فالتلاتة دول فاضيين لحد ما نضيفهم.
 *
 * المشاريع: الباك إند مفيهوش أي جدول لمشاريع التخرج ولا الإشراف، فبترجع صفحة
 * فاضية، والاعتماد بيرجع NotFound بكود واضح عشان الشاشة تعرض "قريباً".
 */
class RealFacultyRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : FacultyRepository {

    override suspend fun loadProfile(): AppResult<FacultyProfile> {
        val uid = currentUserId() ?: return AppResult.Failure(AppError.Unauthorized)

        val account = gateway.rows(
            "rest/v1/profiles",
            mapOf("select" to "full_name", "id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(PROFILE_NOT_FOUND_CODE))

        val record = gateway.rows(
            "rest/v1/faculty_academic_records",
            mapOf("select" to SELECT, "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(RECORD_NOT_FOUND_CODE))

        val profile = profileOf(account, record)
            ?: return AppResult.Failure(AppError.MalformedResponse)

        return AppResult.Success(profile)
    }

    /** مفيش مشاريع تخرج في الباك إند لسه، فصفحة فاضية. */
    override suspend fun loadProjects(
        page: PageRequest
    ): AppResult<Page<FacultyProject>> = AppResult.Success(Page(items = emptyList()))

    override suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>> =
        AppResult.Failure(AppError.NotFound(PROJECTS_COMING_SOON_CODE))

    private fun profileOf(
        account: Map<String, Any?>,
        record: Map<String, Any?>
    ): FacultyProfile? {
        val name = AppRows.text(account, "full_name") ?: return null
        val department = AppRows.text(record, "department") ?: return null
        val title = titleOf(AppRows.text(record, "academic_title")) ?: return null

        return FacultyProfile(
            displayName = name,
            initial = name.trim().take(1),
            department = department,
            specialization = AppRows.text(record, "specialization").orEmpty(),
            academicTitle = title,
            college = "",
            degree = "",
            hiredYear = 0
        )
    }

    /** أكواد الباك إند بحروف كبيرة، و ASSISTANT_LECTURER بتتحسب LECTURER. */
    private fun titleOf(code: String?): AcademicTitle? = when (code?.uppercase()) {
        "PROFESSOR" -> AcademicTitle.PROFESSOR
        "ASSOCIATE_PROFESSOR" -> AcademicTitle.ASSOCIATE_PROFESSOR
        "ASSISTANT_PROFESSOR" -> AcademicTitle.ASSISTANT_PROFESSOR
        "LECTURER", "ASSISTANT_LECTURER" -> AcademicTitle.LECTURER
        "TEACHING_ASSISTANT" -> AcademicTitle.TEACHING_ASSISTANT
        else -> null
    }

    private companion object {
        const val SELECT = "department,specialization,academic_title"
        const val PROFILE_NOT_FOUND_CODE = "FACULTY_PROFILE_NOT_FOUND"
        const val RECORD_NOT_FOUND_CODE = "FACULTY_RECORD_NOT_FOUND"
        const val PROJECTS_COMING_SOON_CODE = "FACULTY_PROJECTS_COMING_SOON"
    }
}
