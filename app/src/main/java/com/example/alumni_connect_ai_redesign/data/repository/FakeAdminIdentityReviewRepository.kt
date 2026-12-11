package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.IdentityRequestDto
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** طلبا هوية تجريبية (إطار ٥٣ بيعرض الأول: خريج · نظم المعلومات · ٢٠٢٥ · ٢٤ نوفمبر). */
class FakeAdminIdentityReviewRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT
) : AdminIdentityReviewRepository {

    private val mutex = Mutex()

    private val queue: MutableList<IdentityRequestDto> =
        if (scenario == AdminScenario.EMPTY) {
            mutableListOf()
        } else {
            mutableListOf(
                IdentityRequestDto("idr-1", "graduate", "نظم المعلومات", 2025, "2026-11-24T09:00:00Z", "SYNTH-••••"),
                IdentityRequestDto("idr-2", "student", "علوم الحاسب", null, "2026-11-25T11:15:00Z", "SYNTH-••••")
            )
        }

    override suspend fun loadQueue(): AppResult<List<IdentityRequest>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            snapshot()
        }
    }

    override suspend fun decide(
        requestId: String,
        decision: IdentityDecision,
        reason: String
    ): AppResult<List<IdentityRequest>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            requireAdminReason(reason, AdminReasonLimits.DECISION_MIN)
            if (!queue.removeAll { it.id == requestId }) throw TransportFailure(TransportError.NotFound("request"))
            snapshot()
        }
    }

    private fun snapshot(): List<IdentityRequest> = queue.map { AdminMapper.toDomain(it) }
}
