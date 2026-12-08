package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.domain.model.CompanyAccess
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyFieldError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunity
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityFieldError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.CompanyVerification
import com.example.alumni_connect_ai_redesign.domain.model.DeadlineText
import com.example.alumni_connect_ai_redesign.domain.model.MemberFieldError
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityRules
import com.example.alumni_connect_ai_redesign.feature.company.domain.CompanyOpportunityValidation
import com.example.alumni_connect_ai_redesign.feature.company.domain.CompanyValidation
import com.example.alumni_connect_ai_redesign.feature.company.domain.MemberValidation
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** قواعد الشركة النقية: التحقق وصلاحيات الفرص (إطارات ٤١، ٤٣، ٤٥-٤٧). */
class CompanyRulesTest {

    private val feature = "CompanyRules"

    private fun opp(kind: OpportunityKind, status: CompanyOpportunityStatus) = CompanyOpportunity(
        id = "o", title = "t", kind = kind, status = status, description = "d",
        deadlineEpochMillis = null, requiresCv = false, applicantCount = 0
    )

    private val verifiedOwner = CompanyAccess(CompanyVerification.VERIFIED, CompanyRole.OWNER)
    private val pendingOwner = CompanyAccess(CompanyVerification.PENDING, CompanyRole.OWNER)
    private val viewer = CompanyAccess(CompanyVerification.VERIFIED, CompanyRole.VIEWER)

    @Test
    fun companyNameIsRequiredAndWebsiteIsOptional() {
        TerminalReport.expectEquals(feature, setOf(CompanyFieldError.NAME_REQUIRED), CompanyValidation.validate(CompanyDraft()))
        TerminalReport.expectTrue(feature, CompanyValidation.validate(CompanyDraft(name = "Nile", website = "https://")).isEmpty(), "bare https:// means no website")
        TerminalReport.expectEquals(feature, setOf(CompanyFieldError.WEBSITE_INVALID), CompanyValidation.validate(CompanyDraft(name = "Nile", website = "nile")))
        TerminalReport.expectTrue(feature, CompanyValidation.validate(CompanyDraft(name = "Nile", website = "https://nile.example")).isEmpty(), "valid website")
        TerminalReport.step(feature, "company draft")
    }

    @Test
    fun memberIdMustBeAUuidAndOwnerCannotBeAssigned() {
        TerminalReport.expectEquals(feature, setOf(MemberFieldError.USER_ID_REQUIRED), MemberValidation.validate(NewMemberDraft()))
        TerminalReport.expectEquals(feature, setOf(MemberFieldError.USER_ID_INVALID), MemberValidation.validate(NewMemberDraft(userId = "abc")))
        TerminalReport.expectTrue(feature, MemberValidation.validate(NewMemberDraft(userId = "123e4567-e89b-42d3-a456-426614174000", role = CompanyRole.VIEWER)).isEmpty(), "valid uuid")
        TerminalReport.expectEquals(
            feature,
            setOf(MemberFieldError.ROLE_NOT_ASSIGNABLE),
            MemberValidation.validate(NewMemberDraft(userId = "123e4567-e89b-42d3-a456-426614174000", role = CompanyRole.OWNER))
        )
        TerminalReport.step(feature, "member draft")
    }

    @Test
    fun opportunityTitleAndDescriptionRequiredDeadlineOptional() {
        TerminalReport.expectEquals(
            feature,
            setOf(CompanyOpportunityFieldError.TITLE_REQUIRED, CompanyOpportunityFieldError.DESCRIPTION_REQUIRED),
            CompanyOpportunityValidation.validate(CompanyOpportunityDraft())
        )
        val ok = CompanyOpportunityDraft(title = "A", description = "B")
        TerminalReport.expectTrue(feature, CompanyOpportunityValidation.validate(ok).isEmpty(), "no deadline is fine")
        TerminalReport.expectEquals(
            feature,
            setOf(CompanyOpportunityFieldError.DEADLINE_INVALID),
            CompanyOpportunityValidation.validate(ok.copy(deadlineText = "30/12/2026"))
        )
        TerminalReport.expectEquals(
            feature,
            setOf(CompanyOpportunityFieldError.DEADLINE_INVALID),
            CompanyOpportunityValidation.validate(ok.copy(deadlineText = "2026-13-40 10:00"))
        )
        TerminalReport.step(feature, "opportunity draft")
    }

    @Test
    fun deadlineTextRoundTrips() {
        val millis = DeadlineText.parse("2026-12-30 10:30")
        TerminalReport.expectTrue(feature, millis != null, "parses")
        TerminalReport.expectEquals(feature, "2026-12-30 10:30", DeadlineText.format(millis!!))
        TerminalReport.step(feature, "deadline round trip")
    }

    @Test
    fun internshipIsNeverEditablePublishableOrClosable() {
        val internship = opp(OpportunityKind.INTERNSHIP, CompanyOpportunityStatus.DRAFT)
        TerminalReport.expectTrue(feature, !OpportunityRules.canEdit(internship, verifiedOwner), "no edit")
        TerminalReport.expectTrue(feature, !OpportunityRules.canPublish(internship, verifiedOwner), "no publish")
        TerminalReport.expectTrue(feature, !OpportunityRules.canClose(internship.copy(status = CompanyOpportunityStatus.PUBLISHED), verifiedOwner), "no close")
        TerminalReport.expectTrue(feature, !OpportunityRules.canPublishNew(OpportunityKind.INTERNSHIP, verifiedOwner), "no publish new")
        TerminalReport.step(feature, "internship draft-only")
    }

    @Test
    fun jobRulesFollowVerificationAndRole() {
        val draft = opp(OpportunityKind.JOB, CompanyOpportunityStatus.DRAFT)
        val published = opp(OpportunityKind.JOB, CompanyOpportunityStatus.PUBLISHED)
        TerminalReport.expectTrue(feature, OpportunityRules.canPublish(draft, verifiedOwner), "verified owner publishes")
        TerminalReport.expectTrue(feature, !OpportunityRules.canPublish(draft, pendingOwner), "pending cannot publish")
        TerminalReport.expectTrue(feature, !OpportunityRules.canPublish(draft, viewer), "viewer cannot publish")
        TerminalReport.expectTrue(feature, OpportunityRules.canClose(published, verifiedOwner), "owner closes")
        TerminalReport.expectTrue(feature, !OpportunityRules.canClose(published, CompanyAccess(CompanyVerification.VERIFIED, CompanyRole.RECRUITER)), "recruiter cannot close")
        TerminalReport.expectTrue(feature, !OpportunityRules.canEdit(published.copy(status = CompanyOpportunityStatus.CLOSED), verifiedOwner), "closed is final")
        TerminalReport.step(feature, "job rules")
    }
}
