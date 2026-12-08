package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AdminGrantReceiptDto
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantReceipt
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import kotlinx.coroutines.delay

/** منح وسحب صلاحية الأدمن. المعرّف [ADMIN_UNKNOWN_ID] بيرجّع NotFound، والسبب بيتحقق منه السيرفر. */
class FakeAdminPermissionRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT,
    private val nowMillis: () -> Long = { FakeAdminModerationRepository.NOW_MILLIS }
) : AdminPermissionRepository {

    override suspend fun setAdmin(
        action: AdminGrantAction,
        userId: String,
        reason: String
    ): AppResult<AdminGrantReceipt> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfAdminError(scenario)
        requireAdminUuid(userId)
        requireAdminReason(reason, AdminReasonLimits.PERMISSION_MIN)
        if (userId.trim().lowercase() == ADMIN_UNKNOWN_ID) throw TransportFailure(TransportError.NotFound("user"))
        AdminMapper.toDomain(
            AdminGrantReceiptDto(
                user_id = userId.trim().lowercase(),
                action = if (action == AdminGrantAction.GRANT) "grant" else "revoke",
                at = Iso8601.format(nowMillis())
            )
        )
    }
}
