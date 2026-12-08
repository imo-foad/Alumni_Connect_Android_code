package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany
import com.example.alumni_connect_ai_redesign.domain.model.VerificationEvent
import com.example.alumni_connect_ai_redesign.domain.model.VerificationEventKind
import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository

/**
 * مراجعة الشركات (٥٢) من Supabase.
 *
 * - الطابور: `get_admin_company_review_queue` (0048) بيرجّع الحرف الأول واسم المنشئ
 *   وتاريخ التحقق كـjsonb، فمفيش قراءة على `profiles` من العميل.
 * - القرار: `review_company` (admin only) وبيكتب سطر في تاريخ التحقق.
 */
class RealAdminCompanyReviewRepository(
    private val gateway: BackendGateway
) : AdminCompanyReviewRepository {

    override suspend fun loadQueue(): AppResult<List<ReviewCompany>> = queue()

    override suspend fun decide(
        companyId: String,
        decision: CompanyDecision,
        reason: String
    ): AppResult<List<ReviewCompany>> {
        if (!AppRows.isUuid(companyId)) return AdminGate.notFound(COMPANY_NOT_FOUND_CODE)
        val note = AdminGate.reason(reason, AdminReasonLimits.DECISION_MIN)
            ?: return AdminGate.invalid(REASON_CODE)
        gateway.rpcRow(
            REVIEW_RPC,
            linkedMapOf(
                "p_company_id" to companyId,
                "p_decision" to decisionCode(decision),
                "p_note" to note
            )
        ).getOrReturn { return it }
        return queue()
    }

    private suspend fun queue(): AppResult<List<ReviewCompany>> {
        val rows = AdminGate.rows(gateway, QUEUE_RPC, linkedMapOf("p_limit" to QUEUE_LIMIT))
            .getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { row -> toReview(row) })
    }

    private fun toReview(row: Map<String, Any?>): ReviewCompany? {
        val id = AppRows.text(row, "id") ?: return null
        val name = AppRows.text(row, "name").orEmpty()
        val events = ArrayList<VerificationEvent>()
        AppRows.children(row, "history").forEach { event ->
            val at = AppRows.millis(event, "at") ?: return@forEach
            events.add(VerificationEvent(eventKind(AppRows.text(event, "kind")), at))
        }
        return ReviewCompany(
            id = id,
            name = name,
            initial = AppRows.text(row, "initial") ?: AppRows.initial(name),
            creatorName = AppRows.text(row, "creator_name").orEmpty(),
            createdAtMillis = AppRows.millis(row, "created_at") ?: 0L,
            verification = verification(AppRows.text(row, "verification")),
            history = events
        )
    }

    private fun verification(code: String?): CompanyVerification = when (code) {
        VERIFIED_STATUS -> CompanyVerification.VERIFIED
        REJECTED_STATUS -> CompanyVerification.REJECTED
        SUSPENDED_STATUS -> CompanyVerification.SUSPENDED
        else -> CompanyVerification.PENDING
    }

    private fun eventKind(kind: String?): VerificationEventKind = when (kind) {
        VERIFIED_STATUS -> VerificationEventKind.VERIFIED
        REJECTED_STATUS -> VerificationEventKind.REJECTED
        SUSPENDED_STATUS -> VerificationEventKind.SUSPENDED
        else -> VerificationEventKind.CREATED
    }

    private fun decisionCode(decision: CompanyDecision): String = when (decision) {
        CompanyDecision.VERIFY -> VERIFIED_UPPER
        CompanyDecision.REJECT -> REJECTED_UPPER
        CompanyDecision.SUSPEND -> SUSPENDED_UPPER
    }

    private companion object {
        const val QUEUE_RPC = "get_admin_company_review_queue"
        const val REVIEW_RPC = "review_company"
        const val VERIFIED_STATUS = "verified"
        const val REJECTED_STATUS = "rejected"
        const val SUSPENDED_STATUS = "suspended"
        const val VERIFIED_UPPER = "VERIFIED"
        const val REJECTED_UPPER = "REJECTED"
        const val SUSPENDED_UPPER = "SUSPENDED"
        const val COMPANY_NOT_FOUND_CODE = "COMPANY_NOT_FOUND"
        const val REASON_CODE = "ADMIN_REASON_INVALID"
        const val QUEUE_LIMIT = 50
    }
}
