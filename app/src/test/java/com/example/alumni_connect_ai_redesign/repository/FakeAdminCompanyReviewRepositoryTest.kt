package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminCompanyReviewRepositoryTest {
    private val feature = "AdminCompanyReview"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminCompanyReviewRepository(TestDispatchers, 0L, s)

    @Test
    fun threeCompaniesAndDecisionShrinksTheQueue() = runBlocking<Unit> {
        val repo = repo()
        TerminalReport.expectEquals(feature, 3, ok(feature, "load") { repo.loadQueue() }.size)
        failed(feature, "short reason") { repo.decide("co-delta", CompanyDecision.VERIFY, "no") }
        failed(feature, "unknown") { repo.decide("nope", CompanyDecision.VERIFY, "good reason") }
        TerminalReport.expectEquals(feature, 2, ok(feature, "verify") { repo.decide("co-delta", CompanyDecision.VERIFY, "good reason") }.size)
    }

    @Test
    fun emptyAndError() = runBlocking<Unit> {
        TerminalReport.expectTrue(feature, ok(feature, "empty") { repo(AdminScenario.EMPTY).loadQueue() }.isEmpty(), "empty")
        failed(feature, "error") { repo(AdminScenario.ERROR).loadQueue() }
    }
}
