package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository

/**
 * طلبات حذف الحساب (٥٦) من Supabase.
 *
 * - الطابور: `get_account_deletion_queue` (REQUESTED).
 * - القرار: `review_account_deletion_request` بملاحظة ٨-١٠٠٠ حرف.
 * - الإيميل والاسم بيرجعوا من الـRPC، بس الموديل بيعرض الرقم والتاريخ بس.
 */
class RealAdminDeletionRepository(
    private val gateway: BackendGateway
) : AdminDeletionRepository {

    override suspend fun loadRequests(): AppResult<List<DeletionRequest>> {
        AdminGate.ensure(gateway).getOrReturn { return it }
        return requests()
    }

    override suspend fun decide(
        requestId: String,
        decision: DeletionDecision,
        note: String
    ): AppResult<List<DeletionRequest>> {
        if (!AppRows.isUuid(requestId)) return AdminGate.notFound(REQUEST_NOT_FOUND_CODE)
        val trimmed = AdminGate.reason(note, AdminReasonLimits.DELETION_MIN)
            ?: return AdminGate.invalid(NOTE_CODE)
        AdminGate.ensure(gateway).getOrReturn { return it }
        gateway.rpcJson(
            DECIDE_RPC,
            linkedMapOf(
                "p_request_id" to requestId,
                "p_decision" to decisionCode(decision),
                "p_note" to trimmed
            )
        ).getOrReturn { return it }
        return requests()
    }

    private suspend fun requests(): AppResult<List<DeletionRequest>> {
        val rows = AdminGate.rows(
            gateway,
            QUEUE_RPC,
            linkedMapOf("p_status" to REQUESTED_STATUS, "p_limit" to QUEUE_LIMIT)
        ).getOrReturn { return it }
        val out = ArrayList<DeletionRequest>(rows.size)
        rows.forEach { row ->
            val id = AppRows.text(row, "request_id") ?: return@forEach
            out.add(
                DeletionRequest(
                    id = id,
                    requestedAtMillis = AppRows.millis(row, "requested_at") ?: 0L
                )
            )
        }
        return AppResult.Success(out)
    }

    private fun decisionCode(decision: DeletionDecision): String = when (decision) {
        DeletionDecision.APPROVE -> APPROVE
        DeletionDecision.REJECT -> REJECT
    }

    private companion object {
        const val QUEUE_RPC = "get_account_deletion_queue"
        const val DECIDE_RPC = "review_account_deletion_request"
        const val REQUESTED_STATUS = "REQUESTED"
        const val APPROVE = "APPROVE"
        const val REJECT = "REJECT"
        const val REQUEST_NOT_FOUND_CODE = "DELETION_REQUEST_NOT_FOUND"
        const val NOTE_CODE = "ADMIN_REASON_INVALID"
        const val QUEUE_LIMIT = 50
    }
}
