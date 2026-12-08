package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.domain.model.ActingAsRules
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** قاعدة "النشر باسم الشركة": موثّقة + OWNER/RECRUITER بس. */
class ActingAsRulesTest {

    private val feature = "ActingAsRules"

    private fun org(role: CompanyRole?, verified: Boolean = true, canPublish: Boolean = true) = SocialActor(
        id = "org", displayName = "Nile", subtitle = "", initial = "N",
        isOrganization = true, isVerified = verified, canPublish = canPublish, companyRole = role
    )

    private val person = SocialActor("me", "سارة", "", "س", false, false, true)

    @Test
    fun ownerAndRecruiterOfAVerifiedCompanyCanActAs() {
        TerminalReport.expectTrue(feature, ActingAsRules.canActAs(org(CompanyRole.OWNER)), "owner")
        TerminalReport.expectTrue(feature, ActingAsRules.canActAs(org(CompanyRole.RECRUITER)), "recruiter")
        TerminalReport.step(feature, "owner/recruiter allowed")
    }

    @Test
    fun viewerAndUnverifiedAndNoRoleCannot() {
        TerminalReport.expectTrue(feature, !ActingAsRules.canActAs(org(CompanyRole.VIEWER)), "viewer")
        TerminalReport.expectTrue(feature, !ActingAsRules.canActAs(org(CompanyRole.OWNER, verified = false)), "unverified")
        TerminalReport.expectTrue(feature, !ActingAsRules.canActAs(org(null)), "no role")
        TerminalReport.expectTrue(feature, !ActingAsRules.canActAs(org(CompanyRole.OWNER, canPublish = false)), "server says cannot publish")
        TerminalReport.step(feature, "viewer/unverified blocked")
    }

    @Test
    fun switchShowsOnlyWhenAnEligibleCompanyExists() {
        val withCompany = ActingAsRules.options(listOf(person, org(CompanyRole.RECRUITER)))
        val withViewer = ActingAsRules.options(listOf(person, org(CompanyRole.VIEWER)))
        TerminalReport.expectTrue(feature, ActingAsRules.showSwitch(withCompany), "shown for recruiter")
        TerminalReport.expectTrue(feature, !ActingAsRules.showSwitch(withViewer), "hidden for viewer")
        TerminalReport.expectEquals(feature, null, ActingAsRules.actorIdFor(person))
        TerminalReport.expectEquals(feature, "org", ActingAsRules.actorIdFor(org(CompanyRole.OWNER)))
        TerminalReport.step(feature, "switch visibility")
    }
}
