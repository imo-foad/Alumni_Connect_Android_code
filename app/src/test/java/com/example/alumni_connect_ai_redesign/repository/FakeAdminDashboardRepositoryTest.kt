package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminDashboardRepositoryTest {
    private val feature = "AdminDashboard"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminDashboardRepository(TestDispatchers, 0L, s)

    @Test
    fun frameNumbers() = runBlocking<Unit> {
        val d = ok(feature, "load") { repo().loadDashboard() }
        TerminalReport.expectEquals(feature, listOf(3, 5, 2, 4), listOf(d.companiesToReview, d.openReports, d.deletionRequests, d.platformJobs))
        TerminalReport.expectEquals(feature, 0, ok(feature, "empty") { repo(AdminScenario.EMPTY).loadDashboard() }.openReports)
        failed(feature, "error") { repo(AdminScenario.ERROR).loadDashboard() }
    }
}
