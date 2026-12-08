package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.OwnershipReceiptDto
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipReceipt
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipTransferDraft
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import kotlinx.coroutines.delay

/** نقل المالك ونقل المنشئ. المعرّفان UUID، والمعرّف [ADMIN_UNKNOWN_ID] بيرجّع NotFound. */
class FakeAdminOwnershipRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT,
    private val nowMillis: () -> Long = { FakeAdminModerationRepository.NOW_MILLIS }
) : AdminOwnershipRepository {

    override suspend fun transfer(
        kind: OwnershipKind,
        draft: OwnershipTransferDraft
    ): AppResult<OwnershipReceipt> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfAdminError(scenario)
        requireAdminUuid(draft.companyId)
        requireAdminUuid(draft.newUserId)
        requireAdminReason(draft.reason, AdminReasonLimits.PERMISSION_MIN)
        val company = draft.companyId.trim().lowercase()
        val user = draft.newUserId.trim().lowercase()
        if (company == ADMIN_UNKNOWN_ID || user == ADMIN_UNKNOWN_ID) {
            throw TransportFailure(TransportError.NotFound("target"))
        }
        AdminMapper.toDomain(
            OwnershipReceiptDto(
                company_id = company,
                kind = if (kind == OwnershipKind.OWNER) "owner" else "creator",
                new_user_id = user,
                at = Iso8601.format(nowMillis())
            )
        )
    }
}
