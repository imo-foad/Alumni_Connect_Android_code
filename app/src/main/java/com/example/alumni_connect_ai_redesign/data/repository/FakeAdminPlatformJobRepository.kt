package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.PlatformJobDto
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobDraft
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** وظيفتا إطار ٥٥: Platform Data Analyst (مسودة) و Platform Support Analyst (منشورة · ٢ متقدمين). */
class FakeAdminPlatformJobRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT
) : AdminPlatformJobRepository {

    private val mutex = Mutex()

    private val jobs: MutableList<PlatformJobDto> =
        if (scenario == AdminScenario.EMPTY) {
            mutableListOf()
        } else {
            mutableListOf(
                PlatformJobDto("pj-1", "Platform Data Analyst", "تحليل بيانات المنصة وبناء التقارير.", "draft", 0),
                PlatformJobDto("pj-2", "Platform Support Analyst", "دعم المستخدمين ومتابعة البلاغات.", "published", 2)
            )
        }

    private var sequence = 2

    override suspend fun loadJobs(): AppResult<List<PlatformJob>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            snapshot()
        }
    }

    override suspend fun loadJob(jobId: String): AppResult<PlatformJob> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            AdminMapper.toDomain(find(jobId))
        }
    }

    override suspend fun create(draft: PlatformJobDraft, publish: Boolean): AppResult<PlatformJob> =
        mutex.withLock {
            apiCall(dispatchers) {
                delay(latencyMillis)
                failIfAdminError(scenario)
                requireFields(draft)
                sequence += 1
                val created = PlatformJobDto(
                    id = "pj-$sequence",
                    title = draft.title.trim(),
                    description = draft.description.trim(),
                    status = if (publish) "published" else "draft",
                    applicant_count = 0
                )
                jobs += created
                AdminMapper.toDomain(created)
            }
        }

    override suspend fun update(jobId: String, draft: PlatformJobDraft, publish: Boolean): AppResult<PlatformJob> =
        mutex.withLock {
            apiCall(dispatchers) {
                delay(latencyMillis)
                failIfAdminError(scenario)
                requireFields(draft)
                val current = find(jobId)
                if (current.status != "draft") throw TransportFailure(TransportError.Conflict("draft_only"))
                val updated = current.copy(
                    title = draft.title.trim(),
                    description = draft.description.trim(),
                    status = if (publish) "published" else "draft"
                )
                jobs[jobs.indexOf(current)] = updated
                AdminMapper.toDomain(updated)
            }
        }

    override suspend fun close(jobId: String): AppResult<List<PlatformJob>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            val current = find(jobId)
            if (current.status != "published") throw TransportFailure(TransportError.Conflict("published_only"))
            jobs[jobs.indexOf(current)] = current.copy(status = "closed")
            snapshot()
        }
    }

    private fun snapshot(): List<PlatformJob> = jobs.map { AdminMapper.toDomain(it) }

    private fun find(jobId: String): PlatformJobDto =
        jobs.firstOrNull { it.id == jobId } ?: throw TransportFailure(TransportError.NotFound("job"))

    private fun requireFields(draft: PlatformJobDraft) {
        if (draft.title.isBlank() || draft.description.isBlank()) {
            throw TransportFailure(TransportError.Validation("job"))
        }
    }
}
