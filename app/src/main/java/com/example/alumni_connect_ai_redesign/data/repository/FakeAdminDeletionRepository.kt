package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.DeletionRequestDto
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** طلبا حذف (إطار ٥٦): ٢٦ نوفمبر و٢٤ نوفمبر. */
class FakeAdminDeletionRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT
) : AdminDeletionRepository {

    private val mutex = Mutex()

    private val requests: MutableList<DeletionRequestDto> =
        if (scenario == AdminScenario.EMPTY) {
            mutableListOf()
        } else {
            mutableListOf(
                DeletionRequestDto("del-1", "2026-11-26T09:00:00Z"),
                DeletionRequestDto("del-2", "2026-11-24T09:00:00Z")
            )
        }

    override suspend fun loadRequests(): AppResult<List<DeletionRequest>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            snapshot()
        }
    }

    override suspend fun decide(
        requestId: String,
        decision: DeletionDecision,
        note: String
    ): AppResult<List<DeletionRequest>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            requireAdminReason(note, AdminReasonLimits.DELETION_MIN)
            if (!requests.removeAll { it.id == requestId }) throw TransportFailure(TransportError.NotFound("request"))
            snapshot()
        }
    }

    private fun snapshot(): List<DeletionRequest> = requests.map { AdminMapper.toDomain(it) }
}
