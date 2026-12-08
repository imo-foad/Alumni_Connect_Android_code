package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyOpportunityDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft
import com.example.alumni_connect_ai_redesign.domain.model.DeadlineText
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository
import kotlinx.coroutines.delay

/**
 * حالات فرص الشركة:
 * - [DEFAULT]: تدريب BI Intern مسودة، ووظيفة Data Analyst منشورة، ووظيفة مقفولة (إطار ٤٥).
 * - [EMPTY]: مفيش فرص.
 * - [UNVERIFIED]: الشركة غير موثّقة، النشر بيترفض بـ`company_unverified`.
 * - [ERROR]: فشل شبكة.
 */
enum class CompanyOpportunitiesScenario { DEFAULT, EMPTY, UNVERIFIED, ERROR }

/**
 * تنفيذ مؤقت لفرص الشركة. القواعد زي السيرفر المتوقع: التدريب الداخلي مسودة
 * فقط ولا يتعدّل ولا يتنشر ولا يتقفل، والنشر والتعديل والإغلاق لـ JOB، ولا حذف.
 */
class FakeCompanyOpportunityRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: CompanyOpportunitiesScenario = CompanyOpportunitiesScenario.DEFAULT
) : CompanyOpportunityRepository {

    private val items: MutableList<CompanyOpportunityDto> =
        if (scenario == CompanyOpportunitiesScenario.EMPTY) mutableListOf() else seed()

    override suspend fun loadOpportunities(): AppResult<List<CompanyOpportunity>> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            items.map { CompanyMapper.toDomain(it) }
        }

    override suspend fun loadOpportunity(opportunityId: String): AppResult<CompanyOpportunity> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            CompanyMapper.toDomain(find(opportunityId).second)
        }

    override suspend fun createOpportunity(
        draft: CompanyOpportunityDraft,
        publish: Boolean
    ): AppResult<CompanyOpportunity> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        if (publish) {
            checkCanPublish(draft.kind)
        }
        val created = CompanyOpportunityDto(
            id = "opp-new-${items.size + 1}",
            title = draft.title.trim(),
            kind = CompanyMapper.fromKind(draft.kind),
            status = if (publish) "published" else "draft",
            description = draft.description.trim(),
            deadline = deadlineIso(draft),
            requires_cv = draft.requiresCv,
            applicant_count = 0
        )
        items.add(0, created)
        CompanyMapper.toDomain(created)
    }

    override suspend fun updateOpportunity(
        opportunityId: String,
        draft: CompanyOpportunityDraft
    ): AppResult<CompanyOpportunity> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        val (index, current) = find(opportunityId)
        if (current.kind != "job" || current.status == "closed") {
            throw TransportFailure(TransportError.Conflict("not_editable"))
        }
        val updated = current.copy(
            title = draft.title.trim(),
            description = draft.description.trim(),
            deadline = deadlineIso(draft),
            requires_cv = draft.requiresCv
        )
        items[index] = updated
        CompanyMapper.toDomain(updated)
    }

    override suspend fun publishOpportunity(opportunityId: String): AppResult<CompanyOpportunity> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            val (index, current) = find(opportunityId)
            checkCanPublish(CompanyMapper.kind(current.kind))
            if (current.status != "draft") throw TransportFailure(TransportError.Conflict("invalid_status"))
            val updated = current.copy(status = "published")
            items[index] = updated
            CompanyMapper.toDomain(updated)
        }

    override suspend fun closeOpportunity(opportunityId: String): AppResult<CompanyOpportunity> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            val (index, current) = find(opportunityId)
            if (current.kind != "job") throw TransportFailure(TransportError.Conflict("internship_draft_only"))
            if (current.status != "published") throw TransportFailure(TransportError.Conflict("invalid_status"))
            val updated = current.copy(status = "closed")
            items[index] = updated
            CompanyMapper.toDomain(updated)
        }

    private fun checkCanPublish(kind: OpportunityKind) {
        if (kind != OpportunityKind.JOB) {
            throw TransportFailure(TransportError.Conflict("internship_draft_only"))
        }
        if (scenario == CompanyOpportunitiesScenario.UNVERIFIED) {
            throw TransportFailure(TransportError.Forbidden("company_unverified"))
        }
    }

    private fun find(opportunityId: String): Pair<Int, CompanyOpportunityDto> {
        val index = items.indexOfFirst { it.id == opportunityId }
        if (index < 0) throw TransportFailure(TransportError.NotFound("opportunity"))
        return index to items[index]
    }

    private fun deadlineIso(draft: CompanyOpportunityDraft): String? =
        DeadlineText.parse(draft.deadlineText)?.let { Iso8601.format(it) }

    private fun seed(): MutableList<CompanyOpportunityDto> = mutableListOf(
        CompanyOpportunityDto(
            id = "opp-1",
            title = "BI Intern",
            kind = "internship",
            status = "draft",
            description = "تدريب في لوحات الأعمال وتحليل البيانات.",
            deadline = null,
            requires_cv = false,
            applicant_count = 0
        ),
        CompanyOpportunityDto(
            id = "opp-2",
            title = "Data Analyst",
            kind = "job",
            status = "published",
            description = "تحليل بيانات العملاء وبناء التقارير.",
            deadline = "2026-12-30T10:00:00Z",
            requires_cv = true,
            applicant_count = 5
        ),
        CompanyOpportunityDto(
            id = "opp-3",
            title = "Backend Engineer",
            kind = "job",
            status = "closed",
            description = "تطوير واجهات برمجية لمنصة التحليلات.",
            deadline = "2026-10-30T10:00:00Z",
            requires_cv = true,
            applicant_count = 31
        )
    )

    private fun failIfScenarioError() {
        if (scenario == CompanyOpportunitiesScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
    }
}
