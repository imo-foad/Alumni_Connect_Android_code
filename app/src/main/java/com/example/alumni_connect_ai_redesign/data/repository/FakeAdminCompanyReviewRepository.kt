package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.ReviewCompanyDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.VerificationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany
import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** ثلاث شركات معلّقة (إطار ٥٢ بيعرض الأولى: Delta Insights · سارة · ١٠ نوفمبر). */
class FakeAdminCompanyReviewRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT
) : AdminCompanyReviewRepository {

    private val mutex = Mutex()

    private val queue: MutableList<ReviewCompanyDto> =
        if (scenario == AdminScenario.EMPTY) {
            mutableListOf()
        } else {
            mutableListOf(
                company("co-delta", "Delta Insights", "D", "سارة", "2026-11-10T09:00:00Z"),
                company("co-orbit", "Orbit Analytics", "O", "كريم", "2026-11-18T10:30:00Z"),
                company("co-cairo", "Cairo Labs", "C", "هبة", "2026-11-22T14:00:00Z")
            )
        }

    override suspend fun loadQueue(): AppResult<List<ReviewCompany>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            snapshot()
        }
    }

    override suspend fun decide(
        companyId: String,
        decision: CompanyDecision,
        reason: String
    ): AppResult<List<ReviewCompany>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            requireAdminReason(reason, AdminReasonLimits.DECISION_MIN)
            if (!queue.removeAll { it.id == companyId }) throw TransportFailure(TransportError.NotFound("company"))
            snapshot()
        }
    }

    private fun snapshot(): List<ReviewCompany> = queue.map { AdminMapper.toDomain(it) }

    private fun company(id: String, name: String, initial: String, creator: String, createdAt: String) =
        ReviewCompanyDto(
            id = id,
            name = name,
            initial = initial,
            creator_name = creator,
            created_at = createdAt,
            verification = "pending_review",
            history = listOf(VerificationEventDto(kind = "created", at = createdAt))
        )
}
