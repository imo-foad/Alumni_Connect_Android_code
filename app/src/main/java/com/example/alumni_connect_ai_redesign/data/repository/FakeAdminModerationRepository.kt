package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.ModerationLogEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ModerationReportDto
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** خمسة بلاغات (إطار ٥٤: "الطابور · ٥") وسجل فيه إجراءان، واحد منهم يتستعاد. */
class FakeAdminModerationRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AdminScenario = AdminScenario.DEFAULT,
    private val nowMillis: () -> Long = { NOW_MILLIS }
) : AdminModerationRepository {

    private val mutex = Mutex()

    private val queue: MutableList<ModerationReportDto> =
        if (scenario == AdminScenario.EMPTY) {
            mutableListOf()
        } else {
            mutableListOf(
                ModerationReportDto("rp-1", "spam", "post", 2, 2, "نص المنشور المُبلَّغ عنه…"),
                ModerationReportDto("rp-2", "harassment", "comment", 1, 5, "نص التعليق…"),
                ModerationReportDto("rp-3", "spam", "post", 1, 9, "رابط ترويجي مكرر…"),
                ModerationReportDto("rp-4", "misinformation", "post", 3, 12, "معلومة مغلوطة عن التقديم…"),
                ModerationReportDto("rp-5", "other", "comment", 1, 20, "تعليق خارج الموضوع…")
            )
        }

    private val log: MutableList<ModerationLogEntryDto> =
        if (scenario == AdminScenario.EMPTY) {
            mutableListOf()
        } else {
            mutableListOf(
                ModerationLogEntryDto("lg-1", "hide", "post", "محتوى ترويجي مخالف", "2026-11-28T10:00:00Z", true),
                ModerationLogEntryDto("lg-2", "dismiss", "comment", "لا مخالفة ظاهرة", "2026-11-27T16:30:00Z", false)
            )
        }

    private var sequence = 10

    override suspend fun loadQueue(): AppResult<List<ModerationReport>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            queue.map { AdminMapper.toDomain(it) }
        }
    }

    override suspend fun loadLog(): AppResult<List<ModerationLogEntry>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            log.map { AdminMapper.toDomain(it) }
        }
    }

    override suspend fun act(
        reportId: String,
        action: ModerationAction,
        reason: String
    ): AppResult<List<ModerationReport>> = mutex.withLock {
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfAdminError(scenario)
            requireAdminReason(reason, AdminReasonLimits.MODERATION_MIN)
            val report = queue.firstOrNull { it.id == reportId } ?: throw TransportFailure(TransportError.NotFound("report"))
            queue.remove(report)
            sequence += 1
            log.add(
                0,
                ModerationLogEntryDto(
                    id = "lg-$sequence",
                    action = AdminMapper.fromAction(action),
                    target = report.target,
                    reason = reason.trim(),
                    at = Iso8601.format(nowMillis()),
                    can_restore = action != ModerationAction.DISMISS
                )
            )
            queue.map { AdminMapper.toDomain(it) }
        }
    }

    override suspend fun restore(logEntryId: String, reason: String): AppResult<List<ModerationLogEntry>> =
        mutex.withLock {
            apiCall(dispatchers) {
                delay(latencyMillis)
                failIfAdminError(scenario)
                requireAdminReason(reason, AdminReasonLimits.MODERATION_MIN)
                val index = log.indexOfFirst { it.id == logEntryId }
                if (index < 0) throw TransportFailure(TransportError.NotFound("log"))
                if (!log[index].can_restore) throw TransportFailure(TransportError.Conflict("not_restorable"))
                log[index] = log[index].copy(can_restore = false)
                log.map { AdminMapper.toDomain(it) }
            }
        }

    companion object {
        /** ٢٨ نوفمبر ٢٠٢٦ ١٢:٠٠ UTC، ثابت عشان الاختبارات تتكرر. */
        const val NOW_MILLIS = 1795694400000L
    }
}
