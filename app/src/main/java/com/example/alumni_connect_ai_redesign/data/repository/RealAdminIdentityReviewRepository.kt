package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository

/**
 * مراجعة الهويات (٥٣) من Supabase.
 *
 * - الطابور: `get_admin_identity_review_queue` (0048) وبيرجّع المرجع مقنّع
 *   (أول ٣ وآخر ٢ حروف بس)، فمفيش بيانات هوية خام على الموبايل.
 * - القرار: `review_human_identity` (VERIFIED/REVOKED) بسبب إلزامي.
 */
class RealAdminIdentityReviewRepository(
    private val gateway: BackendGateway
) : AdminIdentityReviewRepository {

    override suspend fun loadQueue(): AppResult<List<IdentityRequest>> {
        val rows = AdminGate.rows(gateway, QUEUE_RPC, linkedMapOf("p_limit" to QUEUE_LIMIT))
            .getOrReturn { return it }
        val out = ArrayList<IdentityRequest>(rows.size)
        rows.forEach { row ->
            val id = AppRows.text(row, "id") ?: return@forEach
            out.add(
                IdentityRequest(
                    id = id,
                    kind = kind(AppRows.text(row, "kind")),
                    department = AppRows.text(row, "department").orEmpty(),
                    graduationYear = AppRows.number(row, "graduation_year")?.toInt(),
                    requestedAtMillis = AppRows.millis(row, "requested_at") ?: 0L,
                    maskedRef = AppRows.text(row, "masked_ref").orEmpty()
                )
            )
        }
        return AppResult.Success(out)
    }

    override suspend fun decide(
        requestId: String,
        decision: IdentityDecision,
        reason: String
    ): AppResult<List<IdentityRequest>> {
        if (!AppRows.isUuid(requestId)) return AdminGate.notFound(IDENTITY_NOT_FOUND_CODE)
        val note = AdminGate.reason(reason, AdminReasonLimits.DECISION_MIN)
            ?: return AdminGate.invalid(REASON_CODE)
        gateway.rpcJson(
            REVIEW_RPC,
            linkedMapOf(
                "p_identity_id" to requestId,
                "p_decision" to decisionCode(decision),
                "p_note" to note
            )
        ).getOrReturn { return it }
        return loadQueue()
    }

    private fun kind(code: String?): IdentityKind = when (code) {
        STUDENT -> IdentityKind.STUDENT
        FACULTY -> IdentityKind.FACULTY
        COMPANY -> IdentityKind.COMPANY
        ADMIN -> IdentityKind.ADMIN
        else -> IdentityKind.GRADUATE
    }

    private fun decisionCode(decision: IdentityDecision): String = when (decision) {
        IdentityDecision.APPROVE -> VERIFIED_STATUS
        IdentityDecision.REJECT -> REVOKED_STATUS
    }

    private companion object {
        const val QUEUE_RPC = "get_admin_identity_review_queue"
        const val REVIEW_RPC = "review_human_identity"
        const val STUDENT = "student"
        const val FACULTY = "faculty"
        const val COMPANY = "company"
        const val ADMIN = "admin"
        const val VERIFIED_STATUS = "VERIFIED"
        const val REVOKED_STATUS = "REVOKED"
        const val IDENTITY_NOT_FOUND_CODE = "IDENTITY_NOT_FOUND"
        const val REASON_CODE = "ADMIN_REASON_INVALID"
        const val QUEUE_LIMIT = 50
    }
}
