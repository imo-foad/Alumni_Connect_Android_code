package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyAccessDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyDashboardDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyStatsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.VerificationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDashboard
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyProfile
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import kotlinx.coroutines.delay

/**
 * حالات مستودع الشركة:
 * - [DEFAULT]: مالك شركة موثّقة (إطار ٣٩).
 * - [PENDING]: مالك شركة غير موثّقة، النشر مقفول (إطار ٤٠).
 * - [NO_COMPANY]: هوية شركة من غير شركة بعد — الواجهة بتعرض "إنشاء شركة" (إطار ٤١).
 * - [VIEWER]: عضو بدور مشاهد.
 * - [ERROR]: فشل شبكة.
 */
enum class CompanyScenario { DEFAULT, PENDING, NO_COMPANY, VIEWER, ERROR }

/**
 * تنفيذ مؤقت للشركة. بيانات إطارات ٣٩-٤٢ ("Nile Analytics"). إنشاء شركة
 * بيبدأ بحالة `pending_review` ومن غير أي توثيق تلقائي (إطار ٤١/٤٢).
 */
class FakeCompanyRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: CompanyScenario = CompanyScenario.DEFAULT
) : CompanyRepository, CompanyAccessRepository {

    private var profile: CompanyProfileDto? =
        if (scenario == CompanyScenario.NO_COMPANY) null else seedProfile()

    private var stats: CompanyStatsDto = when (scenario) {
        CompanyScenario.NO_COMPANY -> CompanyStatsDto(0, 0, 0, 0)
        CompanyScenario.PENDING -> CompanyStatsDto(0, 1, 3, 5)
        else -> CompanyStatsDto(3, 1, 3, 5)
    }

    override suspend fun loadDashboard(): AppResult<CompanyDashboard> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        CompanyMapper.toDomain(CompanyDashboardDto(profile = requireProfile(), stats = stats))
    }

    override suspend fun loadProfile(): AppResult<CompanyProfile> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        CompanyMapper.toDomain(requireProfile())
    }

    override suspend fun loadAccess(): AppResult<CompanyAccess> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfScenarioError()
        val current = requireProfile()
        CompanyMapper.toDomain(CompanyAccessDto(verification = current.verification, role = current.role))
    }

    override suspend fun createCompany(draft: CompanyDraft): AppResult<CompanyProfile> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfScenarioError()
            if (profile != null) throw TransportFailure(TransportError.Conflict("company_exists"))

            val name = draft.name.trim()
            val website = draft.website.trim().takeIf { it.isNotEmpty() && it != "https://" }
            val created = CompanyProfileDto(
                id = "cmp-new",
                name = name,
                initial = name.take(1),
                sector = "",
                city = "",
                website = website,
                description = draft.description.trim(),
                verification = "pending_review",
                role = "owner",
                history = listOf(VerificationEventDto(kind = "created", at = "2026-11-26T12:00:00Z"))
            )
            profile = created
            stats = CompanyStatsDto(0, 0, 1, 0)
            CompanyMapper.toDomain(created)
        }

    private fun requireProfile(): CompanyProfileDto =
        profile ?: throw TransportFailure(TransportError.NotFound("company"))

    private fun seedProfile(): CompanyProfileDto {
        val verified = scenario != CompanyScenario.PENDING
        return CompanyProfileDto(
            id = "cmp-1",
            name = "Nile Analytics",
            initial = "N",
            sector = "تحليل بيانات",
            city = "القاهرة",
            website = "https://nile-analytics.example",
            description = "شركة تحليل بيانات بتخدم البنوك والجامعات.",
            verification = if (verified) "verified" else "pending_review",
            role = if (scenario == CompanyScenario.VIEWER) "viewer" else "owner",
            history = if (verified) {
                listOf(
                    VerificationEventDto(kind = "verified", at = "2026-11-12T09:00:00Z"),
                    VerificationEventDto(kind = "created", at = "2026-11-10T09:00:00Z")
                )
            } else {
                listOf(VerificationEventDto(kind = "created", at = "2026-11-10T09:00:00Z"))
            }
        )
    }

    private fun failIfScenarioError() {
        if (scenario == CompanyScenario.ERROR) throw TransportFailure(TransportError.NoConnection)
    }
}
