package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminReasonRules
import com.example.alumni_connect_ai_redesign.feature.admin.domain.AdminUserIdRules
import com.example.alumni_connect_ai_redesign.feature.admin.domain.PlatformJobValidation
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** قواعد الأدمن: السبب (٥-١٠٠٠ و٨-١٠٠٠)، معرّف UUID، وحقول وظيفة المنصة. */
class AdminRulesTest {

    private val feature = "AdminRules"

    @Test
    fun reasonBounds() {
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, AdminReasonRules.validate("   ", 5))
        TerminalReport.expectEquals(feature, ReasonError.TOO_SHORT, AdminReasonRules.validate("abcd", 5))
        TerminalReport.expectEquals(feature, null, AdminReasonRules.validate("abcde", 5))
        TerminalReport.expectEquals(feature, null, AdminReasonRules.validate("a".repeat(1000), 8))
        TerminalReport.expectEquals(feature, ReasonError.TOO_LONG, AdminReasonRules.validate("a".repeat(1001), 8))
        TerminalReport.expectEquals(feature, ReasonError.TOO_SHORT, AdminReasonRules.validate("1234567", AdminReasonLimits.DELETION_MIN))
        TerminalReport.step(feature, "reason bounds")
    }

    @Test
    fun userIdMustBeUuid() {
        TerminalReport.expectEquals(feature, UserIdError.REQUIRED, AdminUserIdRules.validate(""))
        TerminalReport.expectEquals(feature, UserIdError.INVALID, AdminUserIdRules.validate("abc"))
        TerminalReport.expectEquals(feature, null, AdminUserIdRules.validate("123e4567-e89b-42d3-a456-426614174000"))
        TerminalReport.step(feature, "uuid")
    }

    @Test
    fun jobNeedsTitleAndDescription() {
        TerminalReport.expectEquals(
            feature,
            setOf(PlatformJobFieldError.TITLE_REQUIRED, PlatformJobFieldError.DESCRIPTION_REQUIRED),
            PlatformJobValidation.validate(PlatformJobDraft())
        )
        TerminalReport.expectTrue(feature, PlatformJobValidation.validate(PlatformJobDraft("t", "d")).isEmpty(), "valid")
    }
}
