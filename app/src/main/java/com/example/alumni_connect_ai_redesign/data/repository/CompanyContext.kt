package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway

/**
 * سياق الشركة المشترك بين مستودعات الشركة الحقيقية: شركة المستخدم الحالي ودوره
 * فيها من `company_memberships` (الـRLS بتسمح للعضو النشط بس بقراءة الشركة).
 *
 * مفيش شركة = `NotFound("company")`، وده اللي بيخلي لوحة الشركة تعرض شاشة الإنشاء.
 * لو المستخدم عضو في أكتر من شركة (الباك إند بيسمح بكده) بناخد الأقدم.
 */
internal class CompanyContext(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) {

    /** الشركة بأكواد الباك إند قبل التحويل لأكواد العقد. */
    data class Snapshot(
        val companyId: String,
        val name: String,
        val website: String?,
        val description: String,
        val verification: String,
        val role: String,
        val createdMillis: Long?
    )

    suspend fun load(): AppResult<Snapshot> {
        val userId = currentUserId()?.takeIf { AppRows.isUuid(it) }
            ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = when (
            val result = gateway.rows(
                MEMBERSHIPS_PATH,
                mapOf(
                    "select" to MEMBERSHIP_SELECT,
                    "user_id" to "eq." + userId,
                    "is_active" to "eq.true",
                    "order" to "created_at.asc",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val membership = rows.firstOrNull() ?: return notFound()
        val membershipCompanyId = AppRows.text(membership, "company_id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        // الشركة بتيجي مضمّنة في العضوية؛ لو مش موجودة بنقراها باستعلام مستقل.
        val company = AppRows.child(membership, "companies")
            ?: when (val result = companyRow(membershipCompanyId)) {
                is AppResult.Failure -> return result
                is AppResult.Success -> result.value
            }
        val companyId = AppRows.text(company, "id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(
            Snapshot(
                companyId = companyId,
                name = AppRows.text(company, "name").orEmpty(),
                website = AppRows.text(company, "website"),
                description = AppRows.text(company, "description").orEmpty(),
                verification = verificationCode(AppRows.text(company, "verification_status")),
                role = roleCode(AppRows.text(membership, "role")),
                createdMillis = AppRows.millis(company, "created_at")
            )
        )
    }

    private suspend fun companyRow(companyId: String): AppResult<Map<String, Any?>> {
        val rows = when (
            val result = gateway.rows(
                COMPANIES_PATH,
                mapOf(
                    "select" to COMPANY_SELECT,
                    "id" to "eq." + companyId,
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound()
        return AppResult.Success(row)
    }

    private fun notFound(): AppResult.Failure =
        AppResult.Failure(AppError.NotFound(COMPANY_NOT_FOUND_CODE))

    companion object {
        const val COMPANY_NOT_FOUND_CODE = "company_not_found"

        private const val MEMBERSHIPS_PATH = "rest/v1/company_memberships"
        private const val COMPANIES_PATH = "rest/v1/companies"
        private const val COMPANY_SELECT =
            "id,name,website,description,verification_status,created_at"
        private const val MEMBERSHIP_SELECT =
            "company_id,role,companies(id,name,website,description,verification_status,created_at)"

        /** أكواد الباك إند (UPPER) → أكواد العقد اللي CompanyMapper بيقراها. */
        fun verificationCode(value: String?): String = when (value) {
            "VERIFIED" -> "verified"
            "REJECTED" -> "rejected"
            "SUSPENDED" -> "suspended"
            else -> "pending_review"
        }

        fun roleCode(value: String?): String = when (value) {
            "OWNER" -> "owner"
            "RECRUITER" -> "recruiter"
            else -> "viewer"
        }

        /** أكواد العقد (lower) → أكواد الباك إند (UPPER). */
        fun backendRole(role: String): String = role.uppercase()
    }
}
