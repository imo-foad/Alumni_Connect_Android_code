package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTitle
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProfile
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProject
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository

/**
 * هيئة التدريس من الباك إند الحقيقي.
 *
 * السجل: profiles.full_name + صف faculty_academic_records بتاع المستخدم نفسه
 * (RLS بيرجّع صفّه بس). الجدول فيه department و specialization و academic_title
 * وبس، مفيش كلية ولا درجة ولا سنة تعيين، فالتلاتة دول فاضيين لحد ما نضيفهم.
 *
 * المشاريع: `graduation_projects` بسياسة المشرف (supervisor_profile_id هو الحساب
 * الحالي)، والطلبة من `graduation_project_students` بالاسم المخزّن على السيرفر.
 * الاعتماد = status='completed' مع progress_percent=100 لأن قيد القاعدة بيربط
 * الاتنين، والمسموح للتطبيق تعديل العمودين دول بس.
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

    override suspend fun loadProjects(
        page: PageRequest
    ): AppResult<Page<FacultyProject>> {
        val uid = currentUserId() ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = gateway.rows(
            PROJECTS_PATH,
            mapOf(
                "select" to PROJECT_SELECT,
                "supervisor_profile_id" to "eq.$uid",
                "order" to "created_at.desc,id.desc"
            ) + OffsetPaging.query(page)
        ).getOrReturn { return it }
        val ids = ArrayList<String>(rows.size)
        rows.forEach { row -> AppRows.text(row, "id")?.let { ids.add(it) } }
        val students = if (ids.isEmpty()) {
            emptyList()
        } else {
            gateway.rows(
                STUDENTS_PATH,
                mapOf(
                    "select" to "project_id,student_name",
                    "project_id" to "in.(" + ids.joinToString(",") + ")",
                    "order" to "student_name.asc"
                )
            ).getOrReturn { return it }
        }
        val items = rows.mapNotNull { row -> toProject(row, students) }
        return AppResult.Success(OffsetPaging.page(items, page))
    }

    override suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>> {
        if (!AppRows.isUuid(projectId)) {
            return AppResult.Failure(AppError.NotFound(PROJECT_NOT_FOUND_CODE))
        }
        val uid = currentUserId() ?: return AppResult.Failure(AppError.Unauthorized)
        // الاعتماد = المشروع خلص: القيد في القاعدة بيرفض completed من غير 100%.
        val updated = gateway.update(
            PROJECTS_PATH,
            mapOf("id" to "eq.$projectId", "supervisor_profile_id" to "eq.$uid"),
            mapOf("status" to COMPLETED_STATUS, "progress_percent" to FULL_PROGRESS)
        ).getOrReturn { return it }
        if (updated.isEmpty()) {
            return AppResult.Failure(AppError.NotFound(PROJECT_NOT_FOUND_CODE))
        }
        return when (val reloaded = loadProjects(PageRequest(limit = RELOAD_LIMIT))) {
            is AppResult.Failure -> reloaded
            is AppResult.Success -> AppResult.Success(reloaded.value.items)
        }
    }

    /** صف مشروع + أسماء طلبته، بنفس شكل [FacultyProject] اللي الشاشة بتقراه. */
    private fun toProject(
        row: Map<String, Any?>,
        students: List<Map<String, Any?>>
    ): FacultyProject? {
        val id = AppRows.text(row, "id") ?: return null
        val names = ArrayList<String>()
        students.forEach { student ->
            if (AppRows.text(student, "project_id") != id) return@forEach
            AppRows.text(student, "student_name")?.let { names.add(it) }
        }
        return FacultyProject(
            id = id,
            title = AppRows.text(row, "title").orEmpty(),
            students = names,
            term = AppRows.text(row, "term").orEmpty(),
            status = when (AppRows.text(row, "status")) {
                COMPLETED_STATUS -> FacultyProjectStatus.COMPLETED
                else -> FacultyProjectStatus.IN_PROGRESS
            },
            progressPercent = (AppRows.number(row, "progress_percent") ?: 0L).toInt()
        )
    }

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
        const val PROJECTS_PATH = "rest/v1/graduation_projects"
        const val STUDENTS_PATH = "rest/v1/graduation_project_students"
        const val PROJECT_SELECT = "id,title,term,status,progress_percent,created_at"
        const val COMPLETED_STATUS = "completed"
        const val FULL_PROGRESS = 100
        const val PROJECT_NOT_FOUND_CODE = "GRADUATION_PROJECT_NOT_FOUND"
        const val RELOAD_LIMIT = OffsetPaging.MAX_LIMIT
    }
}
