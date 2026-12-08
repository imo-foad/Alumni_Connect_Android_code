package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipReceipt
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipTransferDraft
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository

/**
 * نقل ملكية الشركة ونقل منشئها (٥٧) من Supabase.
 *
 * عمليتان مستقلتان في 0048، والاتنين بسبب ٨-١٠٠٠ حرف:
 * - العضوية: `transfer_company_membership_ownership` وبتغيّر دور العضو OWNER بس.
 * - المنشئ: `transfer_company_creator_profile` وبتغيّر companies.created_by بس.
 */
class RealAdminOwnershipRepository(
    private val gateway: BackendGateway
) : AdminOwnershipRepository {

    override suspend fun transfer(
        kind: OwnershipKind,
        draft: OwnershipTransferDraft
    ): AppResult<OwnershipReceipt> {
        if (!AppRows.isUuid(draft.companyId)) return AdminGate.invalid(COMPANY_ID_CODE)
        if (!AppRows.isUuid(draft.newUserId)) return AdminGate.invalid(USER_ID_CODE)
        val reason = AdminGate.reason(draft.reason, AdminReasonLimits.PERMISSION_MIN)
            ?: return AdminGate.invalid(REASON_CODE)
        when (kind) {
            OwnershipKind.OWNER -> gateway.rpcJson(
                OWNER_RPC,
                linkedMapOf(
                    "p_company_id" to draft.companyId,
                    "p_new_owner_id" to draft.newUserId,
                    "p_reason" to reason
                )
            ).getOrReturn { return it }

            OwnershipKind.CREATOR -> gateway.rpcJson(
                CREATOR_RPC,
                linkedMapOf(
                    "p_company_id" to draft.companyId,
                    "p_new_creator_id" to draft.newUserId,
                    "p_reason" to reason
                )
            ).getOrReturn { return it }
        }
        return AppResult.Success(
            OwnershipReceipt(
                companyId = draft.companyId,
                kind = kind,
                newUserId = draft.newUserId,
                atMillis = System.currentTimeMillis()
            )
        )
    }

    private companion object {
        const val OWNER_RPC = "transfer_company_membership_ownership"
        const val CREATOR_RPC = "transfer_company_creator_profile"
        const val COMPANY_ID_CODE = "ADMIN_COMPANY_ID_INVALID"
        const val USER_ID_CODE = "ADMIN_USER_ID_INVALID"
        const val REASON_CODE = "ADMIN_REASON_INVALID"
    }
}
