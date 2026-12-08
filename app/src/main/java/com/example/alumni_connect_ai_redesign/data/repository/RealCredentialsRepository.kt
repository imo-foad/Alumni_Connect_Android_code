package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CredentialRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository

/**
 * الشهادات والدورات من Supabase المحلي.
 *
 * - `certifications`: إدراج/تعديل/حذف لصفوف المستخدم (RLS).
 * - `courses`: الإدراج بياخد `graduate_id` والعنوان، والسيرفر بيختم الصف
 *   `SELF_REPORTED`، والتعديل والحذف مسموحين.
 * - التاريخ بيتكتب أول يناير من السنة المختارة، زي باقي تواريخ الملف، والشاشة
 *   بتعرض السنة بس.
 */
class RealCredentialsRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CredentialsRepository {

    override suspend fun loadCertifications(): AppResult<List<Certification>> = certifications()

    override suspend fun addCertification(
        title: String,
        issuer: String,
        year: Int?
    ): AppResult<List<Certification>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (title.isBlank()) return AppResult.Failure(AppError.Validation(TITLE_REQUIRED_CODE))
        gateway.insert(
            "rest/v1/certifications",
            linkedMapOf(
                "graduate_id" to uid,
                "title" to title.trim(),
                "issuer" to issuer.trim().takeIf { it.isNotEmpty() },
                "issue_date" to year?.let { firstOfJanuary(it) }
            )
        ).getOrReturn { return it }
        return certifications()
    }

    override suspend fun deleteCertification(id: String): AppResult<List<Certification>> {
        gateway.remove("rest/v1/certifications", mapOf("id" to "eq.$id"))
            .getOrReturn { return it }
        return certifications()
    }

    override suspend fun loadCourses(): AppResult<List<Course>> = courses()

    override suspend fun addCourse(
        title: String,
        provider: String,
        year: Int?
    ): AppResult<List<Course>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (title.isBlank()) return AppResult.Failure(AppError.Validation(TITLE_REQUIRED_CODE))
        gateway.insert(
            "rest/v1/courses",
            linkedMapOf(
                "graduate_id" to uid,
                "title" to title.trim(),
                "provider" to provider.trim().takeIf { it.isNotEmpty() },
                "completion_date" to year?.let { firstOfJanuary(it) }
            )
        ).getOrReturn { return it }
        return courses()
    }

    override suspend fun deleteCourse(id: String): AppResult<List<Course>> {
        gateway.remove("rest/v1/courses", mapOf("id" to "eq.$id")).getOrReturn { return it }
        return courses()
    }

    private suspend fun certifications(): AppResult<List<Certification>> {
        val rows = gateway.rows(
            "rest/v1/certifications",
            mapOf("select" to CredentialRowMapper.CERT_SELECT, "order" to "issue_date.desc.nullslast")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { CredentialRowMapper.certification(it) })
    }

    private suspend fun courses(): AppResult<List<Course>> {
        val rows = gateway.rows(
            "rest/v1/courses",
            mapOf("select" to CredentialRowMapper.COURSE_SELECT, "order" to "completion_date.desc.nullslast")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { CredentialRowMapper.course(it) })
    }

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private fun firstOfJanuary(year: Int): String = year.toString() + "-01-01"

    private companion object {
        const val TITLE_REQUIRED_CODE = "CREDENTIAL_TITLE_REQUIRED"
    }
}
