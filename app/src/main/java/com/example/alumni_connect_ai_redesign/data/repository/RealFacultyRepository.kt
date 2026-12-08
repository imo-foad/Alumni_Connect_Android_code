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
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus
import com.example.alumni_connect_ai_redesign.domain.repository.FacultyRepository

/**
 * يقرأ سجل عضو هيئة التدريس ومشروعات التخرج المسندة إليه من Supabase.
 *
 * هوية المشرف لا تأتي من مدخلات الشاشة؛ currentUserId مستخرج من sub في access token،
 * ويُستخدم كفلتر صريح بالإضافة إلى سياسات RLS الموجودة في قاعدة البيانات.
 */
class RealFacultyRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : FacultyRepository {

    override suspend fun loadProfile(): AppResult<FacultyProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)

        val account = gateway.rows(
            "rest/v1/profiles",
            mapOf("select" to "full_name", "id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(PROFILE_NOT_FOUND_CODE))

        // profile_id يساوي auth.uid()؛ الفلتر الصريح يمنع اعتماد الشاشة على RLS وحدها.
        val record = gateway.rows(
            "rest/v1/faculty_academic_records",
            mapOf(
                "select" to FACULTY_RECORD_SELECT,
                "profile_id" to "eq.$uid",
                "limit" to "1"
            )
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(RECORD_NOT_FOUND_CODE))

        val profile = profileOf(account, record)
            ?: return AppResult.Failure(AppError.MalformedResponse)

        return AppResult.Success(profile)
    }

    override suspend fun loadProjects(page: PageRequest): AppResult<Page<FacultyProject>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val offset = when {
            page.cursor == null -> 0
            else -> page.cursor.toIntOrNull()?.takeIf { it >= 0 }
                ?: return AppResult.Failure(AppError.Validation(INVALID_PAGE_CODE))
        }
        val limit = page.limit.coerceIn(1, MAX_PAGE_SIZE)

        val rows = gateway.rows(
            "rest/v1/graduation_projects",
            mapOf(
                "select" to PROJECT_SELECT,
                "supervisor_profile_id" to "eq.$uid",
                "order" to "created_at.desc,id.desc",
                "limit" to (limit + 1).toString(),
                "offset" to offset.toString()
            )
        ).getOrReturn { return it }

        val hasMore = rows.size > limit
        val projects = rows.take(limit).map { row ->
            projectOf(row) ?: return AppResult.Failure(AppError.MalformedResponse)
        }

        return AppResult.Success(
            Page(
                items = projects,
                hasMore = hasMore,
                nextCursor = if (hasMore) (offset + projects.size).toString() else null
            )
        )
    }

    override suspend fun approveProject(projectId: String): AppResult<List<FacultyProject>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)

        val updated = gateway.update(
            path = "rest/v1/graduation_projects",
            query = mapOf(
                "id" to "eq.$projectId",
                "supervisor_profile_id" to "eq.$uid",
                "status" to "eq.in_progress"
            ),
            body = mapOf(
                "status" to "completed",
                "progress_percent" to 100
            )
        ).getOrReturn { return it }

        // صف فاضي يعني أن المشروع غير موجود أو ليس تحت إشراف الحساب الحالي.
        if (updated.isEmpty()) {
            return AppResult.Failure(AppError.NotFound(PROJECT_NOT_FOUND_CODE))
        }

        // عقد approveProject يرجّع القائمة كاملة؛ نجمع الصفحات بعد التحديث بدل إسقاط ما بعد أول 100 مشروع.
        return loadAllProjects()
    }

    private suspend fun loadAllProjects(): AppResult<List<FacultyProject>> {
        val result = mutableListOf<FacultyProject>()
        val visitedCursors = mutableSetOf<String>()
        var cursor: String? = null
        var pageCount = 0

        while (true) {
            if (++pageCount > MAX_PAGE_COUNT) {
                return AppResult.Failure(AppError.MalformedResponse)
            }

            val page = when (val loaded = loadProjects(PageRequest(cursor = cursor, limit = MAX_PAGE_SIZE))) {
                is AppResult.Success -> loaded.value
                is AppResult.Failure -> return AppResult.Failure(loaded.error)
            }
            result += page.items

            if (!page.hasMore) return AppResult.Success(result)

            val nextCursor = page.nextCursor
                ?: return AppResult.Failure(AppError.MalformedResponse)
            if (!visitedCursors.add(nextCursor)) {
                return AppResult.Failure(AppError.MalformedResponse)
            }
            cursor = nextCursor
        }
    }

    private suspend fun userId(): String? =
        currentUserId()?.takeIf { AppRows.isUuid(it) }

    private fun profileOf(
        account: Map<String, Any?>,
        record: Map<String, Any?>
    ): FacultyProfile? {
        val name = AppRows.text(account, "full_name") ?: return null
        val department = AppRows.text(record, "department") ?: return null
        val specialization = AppRows.text(record, "specialization") ?: return null
        val title = titleOf(AppRows.text(record, "academic_title")) ?: return null

        return FacultyProfile(
            displayName = name,
            initial = AppRows.initial(name),
            department = department,
            specialization = specialization,
            academicTitle = title,
            // الأعمدة دي غير موجودة في سجل الهيئة الحالي؛ الشاشة لا تعرضها كقيم وهمية.
            college = "",
            degree = "",
            hiredYear = 0
        )
    }

    private fun projectOf(row: Map<String, Any?>): FacultyProject? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        val term = AppRows.text(row, "term") ?: return null
        val status = when (AppRows.text(row, "status")?.lowercase()) {
            "in_progress" -> FacultyProjectStatus.IN_PROGRESS
            "completed" -> FacultyProjectStatus.COMPLETED
            else -> return null
        }
        val progress = AppRows.number(row, "progress_percent")
            ?.takeIf { it in 0L..100L }
            ?.toInt()
            ?: return null
        val students = AppRows.children(row, "students")
            .mapNotNull { AppRows.text(it, "student_name") }

        return FacultyProject(
            id = id,
            title = title,
            students = students,
            term = term,
            status = status,
            progressPercent = progress
        )
    }

    /** أكواد الرتب في قاعدة البيانات uppercase، بينما النموذج يستخدم enum للعرض. */
    private fun titleOf(code: String?): AcademicTitle? = when (code?.uppercase()) {
        "PROFESSOR" -> AcademicTitle.PROFESSOR
        "ASSOCIATE_PROFESSOR" -> AcademicTitle.ASSOCIATE_PROFESSOR
        "ASSISTANT_PROFESSOR" -> AcademicTitle.ASSISTANT_PROFESSOR
        "LECTURER" -> AcademicTitle.LECTURER
        "ASSISTANT_LECTURER" -> AcademicTitle.ASSISTANT_LECTURER
        "TEACHING_ASSISTANT" -> AcademicTitle.TEACHING_ASSISTANT
        else -> null
    }

    private companion object {
        const val FACULTY_RECORD_SELECT = "department,specialization,academic_title"
        const val PROJECT_SELECT =
            "id,title,term,status,progress_percent,students:graduation_project_students(student_name)"
        const val PROFILE_NOT_FOUND_CODE = "FACULTY_PROFILE_NOT_FOUND"
        const val RECORD_NOT_FOUND_CODE = "FACULTY_RECORD_NOT_FOUND"
        const val PROJECT_NOT_FOUND_CODE = "FACULTY_PROJECT_NOT_FOUND"
        const val INVALID_PAGE_CODE = "FACULTY_PROJECT_PAGE_INVALID"
        const val MAX_PAGE_SIZE = 100
        const val MAX_PAGE_COUNT = 100
    }
}
