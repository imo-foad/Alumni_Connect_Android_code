package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحويل أكواد الأدمن لنماذج الدومين. */
class AdminMapperTest {

    private val feature = "AdminMapper"

    @Test
    fun dashboardMapsNumbers() {
        val d = AdminMapper.toDomain(AdminDashboardDto(3, 5, 2, 4))
        TerminalReport.expectEquals(feature, listOf(3, 5, 2, 4), listOf(d.companiesToReview, d.openReports, d.deletionRequests, d.platformJobs))
    }

    @Test
    fun codesMapBothWays() {
        TerminalReport.expectEquals(feature, ModerationAction.HIDE, AdminMapper.action("hide"))
        TerminalReport.expectEquals(feature, "dismiss", AdminMapper.fromAction(ModerationAction.DISMISS))
        TerminalReport.expectEquals(feature, PlatformJobStatus.PUBLISHED, AdminMapper.jobStatus("published"))
        TerminalReport.expectEquals(feature, "draft", AdminMapper.fromJobStatus(PlatformJobStatus.DRAFT))
        TerminalReport.expectEquals(feature, IdentityKind.GRADUATE, AdminMapper.identityKind("graduate"))
        TerminalReport.expectEquals(feature, ReportReason.SPAM, AdminMapper.reason("spam"))
        TerminalReport.expectEquals(feature, ReportTarget.COMMENT, AdminMapper.target("comment"))
    }

    @Test
    fun identityRequestKeepsNullYear() {
        val r = AdminMapper.toDomain(IdentityRequestDto("i", "student", "cs", null, "2026-11-25T11:15:00Z", "SYNTH-••••"))
        TerminalReport.expectEquals(feature, null, r.graduationYear)
        TerminalReport.expectEquals(feature, IdentityKind.STUDENT, r.kind)
    }
}
