package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.mapper.ApplicantMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantCvDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantDetailDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantEventDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ApplicantSummaryDto
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantDetail
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantFilter
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantSummary
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository
import kotlinx.coroutines.delay

/**
 * حالات المتقدمين: [DEFAULT] خمسة متقدمين (إطار ٤٨)، [EMPTY] إطار ٤٩،
 * [VIEWER] قراءة فقط، [ERROR] فشل شبكة.
 */
enum class ApplicantsScenario { DEFAULT, EMPTY, VIEWER, ERROR }

/**
 * تنفيذ مؤقت للمتقدمين. "الآن" ثابت (٢٦ نوفمبر ٢٠٢٦) فأعمار الطلبات حتمية.
 * الانتقالات المسموحة بيحسبها الـfake زي ما السيرفر هيعمل (مش الواجهة)، والقرار
 * غير المسموح بيرجّع Conflict، والمشاهد بيرجّع Forbidden.
 */
class FakeApplicantRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: ApplicantsScenario = ApplicantsScenario.DEFAULT
) : ApplicantRepository {

    private val details: MutableMap<String, ApplicantDetailDto> =
        if (scenario == ApplicantsScenario.EMPTY) linkedMapOf() else seed()

    override suspend fun loadApplicants(
        filter: ApplicantFilter,
        page: PageRequest
    ): AppResult<Page<ApplicantSummary>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        val matching = details.values
            .filter { filter.matches(ApplicantMapper.status(it.status)) }
            .map { summaryOf(it) }
        val start = page.cursor?.toIntOrNull() ?: 0
        val end = (start + page.limit).coerceAtMost(matching.size)
        val slice = matching.subList(start.coerceAtMost(end), end)
            .map { ApplicantMapper.toDomain(it, NOW_MILLIS) }
        Page(items = slice, hasMore = end < matching.size, nextCursor = if (end < matching.size) end.toString() else null)
    }

    override suspend fun loadApplicant(applicantId: String): AppResult<ApplicantDetail> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            ApplicantMapper.toDomain(find(applicantId), NOW_MILLIS)
        }

    override suspend fun decide(
        applicantId: String,
        status: ApplicantStatus
    ): AppResult<ApplicantDetail> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        val current = find(applicantId)
        if (!current.can_decide) throw TransportFailure(TransportError.Forbidden("viewer_read_only"))
        val code = ApplicantMapper.fromStatus(status)
        if (code !in current.allowed_next) {
            throw TransportFailure(TransportError.Conflict("transition_not_allowed"))
        }
        val updated = current.copy(
            status = code,
            history = listOf(ApplicantEventDto(status = code, at = NOW_ISO)) + current.history,
            allowed_next = allowedFrom(status)
        )
        details[applicantId] = updated
        ApplicantMapper.toDomain(updated, NOW_MILLIS)
    }

    private fun find(applicantId: String): ApplicantDetailDto =
        details[applicantId] ?: throw TransportFailure(TransportError.NotFound("applicant"))

    private fun summaryOf(d: ApplicantDetailDto) = ApplicantSummaryDto(
        id = d.id,
        number = d.number,
        opportunity_title = d.opportunity_title,
        applied_at = d.applied_at,
        status = d.status
    )

    /** الانتقالات من حالة معيّنة — قاعدة السيرفر اللي إطار ٥٠ بيقول إنها ليه. */
    private fun allowedFrom(status: ApplicantStatus): List<String> = when (status) {
        ApplicantStatus.NEW -> listOf(ApplicantStatus.REVIEW, ApplicantStatus.REJECTED)
        ApplicantStatus.REVIEW -> listOf(ApplicantStatus.SHORTLISTED, ApplicantStatus.INTERVIEW, ApplicantStatus.REJECTED)
        ApplicantStatus.SHORTLISTED -> listOf(ApplicantStatus.INTERVIEW, ApplicantStatus.ACCEPTED, ApplicantStatus.REJECTED)
        ApplicantStatus.INTERVIEW -> listOf(ApplicantStatus.ACCEPTED, ApplicantStatus.REJECTED)
        ApplicantStatus.ACCEPTED, ApplicantStatus.REJECTED -> emptyList()
    }.map { ApplicantMapper.fromStatus(it) }

    private fun seed(): MutableMap<String, ApplicantDetailDto> {
        val canDecide = scenario != ApplicantsScenario.VIEWER
        fun applicant(
            number: Int,
            title: String,
            appliedAt: String,
            status: ApplicantStatus,
            reviewedAt: String?
        ): ApplicantDetailDto {
            val history = buildList {
                if (reviewedAt != null) add(ApplicantEventDto(ApplicantMapper.fromStatus(status), reviewedAt))
                add(ApplicantEventDto(null, appliedAt))
            }
            return ApplicantDetailDto(
                id = "app-$number",
                number = number,
                opportunity_title = title,
                applied_at = appliedAt,
                status = ApplicantMapper.fromStatus(status),
                cv = ApplicantCvDto(file_name = "CV_2026.pdf", size_kb = 190, active = true),
                history = history,
                allowed_next = allowedFrom(status),
                can_decide = canDecide
            )
        }
        return linkedMapOf(
            "app-1" to applicant(1, "Data Analyst", "2026-11-26T09:00:00Z", ApplicantStatus.NEW, null),
            "app-2" to applicant(2, "Data Analyst", "2026-11-25T09:00:00Z", ApplicantStatus.REVIEW, "2026-11-26T09:00:00Z"),
            "app-3" to applicant(3, "BI Intern", "2026-11-23T09:00:00Z", ApplicantStatus.SHORTLISTED, "2026-11-24T09:00:00Z"),
            "app-4" to applicant(4, "Data Analyst", "2026-11-19T09:00:00Z", ApplicantStatus.INTERVIEW, "2026-11-22T09:00:00Z"),
            "app-5" to applicant(5, "Data Analyst", "2026-11-10T09:00:00Z", ApplicantStatus.NEW, null)
        )
    }

    private fun failIfScenarioError() {
        if (scenario == ApplicantsScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
    }

    companion object {
        const val NOW_MILLIS = 1_795_694_400_000L
        const val NOW_ISO = "2026-11-26T12:00:00Z"
    }
}
