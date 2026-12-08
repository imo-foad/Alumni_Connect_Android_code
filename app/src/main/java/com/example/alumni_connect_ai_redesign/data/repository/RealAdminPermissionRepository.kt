package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantReceipt
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository

/**
 * منح وسحب صلاحية الأدمن (٥٧) من Supabase.
 *
 * `set_platform_admin_access` بمنطق `is_active` (true = منح، false = سحب)،
 * والسبب ٨-١٠٠٠ حرف، والعملية بتتسجّل على السيرفر.
 */
class RealAdminPermissionRepository(
    private val gateway: BackendGateway
) : AdminPermissionRepository {

    override suspend fun setAdmin(
        action: AdminGrantAction,
        userId: String,
        reason: String
    ): AppResult<AdminGrantReceipt> {
        if (!AppRows.isUuid(userId)) return AdminGate.invalid(USER_ID_CODE)
        val trimmed = AdminGate.reason(reason, AdminReasonLimits.PERMISSION_MIN)
            ?: return AdminGate.invalid(REASON_CODE)
        AdminGate.ensure(gateway).getOrReturn { return it }
        gateway.rpcJson(
            SET_RPC,
            linkedMapOf(
                "p_user_id" to userId,
                "p_is_active" to (action == AdminGrantAction.GRANT),
                "p_reason" to trimmed
            )
        ).getOrReturn { return it }
        return AppResult.Success(
            AdminGrantReceipt(
                userId = userId,
                action = action,
                atMillis = System.currentTimeMillis()
            )
        )
    }

    private companion object {
        const val SET_RPC = "set_platform_admin_access"
        const val USER_ID_CODE = "ADMIN_USER_ID_INVALID"
        const val REASON_CODE = "ADMIN_REASON_INVALID"
    }
}
