package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.ApplicantMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CompanyProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.VerificationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.ApplicantStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل الشركة والمتقدمين: كل كود معروف بيتحوّل، وأي كود غريب = خطأ تحويل. */
class CompanyMapperTest {

    private val feature = "CompanyMapper"

    @Test
    fun verificationRoleStatusAndKindCodesRoundTrip() {
        CompanyVerification.entries.forEach {
            TerminalReport.expectEquals(feature, it, CompanyMapper.verification(CompanyMapper.fromVerification(it)))
        }
        CompanyRole.entries.forEach { TerminalReport.expectEquals(feature, it, CompanyMapper.role(CompanyMapper.fromRole(it))) }
        CompanyOpportunityStatus.entries.forEach { TerminalReport.expectEquals(feature, it, CompanyMapper.status(CompanyMapper.fromStatus(it))) }
        OpportunityKind.entries.forEach { TerminalReport.expectEquals(feature, it, CompanyMapper.kind(CompanyMapper.fromKind(it))) }
        ApplicantStatus.entries.forEach { TerminalReport.expectEquals(feature, it, ApplicantMapper.status(ApplicantMapper.fromStatus(it))) }
        TerminalReport.step(feature, "codes round trip")
    }

    @Test
    fun unknownCodesFailToParse() {
        expectParse(feature, "verification") { CompanyMapper.verification("unverified") }
        expectParse(feature, "role") { CompanyMapper.role("admin") }
        expectParse(feature, "opportunity status") { CompanyMapper.status("archived") }
        expectParse(feature, "applicant status") { ApplicantMapper.status("hired") }
        expectParse(feature, "event kind") { CompanyMapper.eventKind("renewed") }
    }

    @Test
    fun profileKeepsHistoryAndRole() {
        val profile = CompanyMapper.toDomain(
            CompanyProfileDto(
                id = "c", name = "N", initial = "N", sector = "s", city = "c", website = null, description = "d",
                verification = "verified", role = "viewer",
                history = listOf(VerificationEventDto("verified", "2026-11-12T09:00:00Z"))
            )
        )
        TerminalReport.expectEquals(feature, CompanyRole.VIEWER, profile.role)
        TerminalReport.expectEquals(feature, 1, profile.history.size)
        TerminalReport.expectTrue(feature, profile.website == null, "website stays null")
    }

    @Test
    fun opportunityDeadlineIsOptionalAndBadDatesFail() {
        val dto = CompanyOpportunityDto("o", "t", "job", "draft", "d", null, false, 0)
        TerminalReport.expectTrue(feature, CompanyMapper.toDomain(dto).deadlineEpochMillis == null, "null deadline")
        expectParse(feature, "bad deadline") { CompanyMapper.toDomain(dto.copy(deadline = "tomorrow")) }
    }

    @Test
    fun applicantAgeIsWholeDaysAndNeverNegative() {
        val day = 86_400_000L
        TerminalReport.expectEquals(feature, 3, ApplicantMapper.ageDays(0L, 3 * day + 5))
        TerminalReport.expectEquals(feature, 0, ApplicantMapper.ageDays(10L, 5L))
    }
}
