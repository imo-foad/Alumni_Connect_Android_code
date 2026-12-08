package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminIdentityReviewRepositoryTest {
    private val feature = "AdminIdentityReview"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminIdentityReviewRepository(TestDispatchers, 0L, s)

    @Test
    fun twoRequestsAndDecisionShrinksTheQueue() = runBlocking<Unit> {
        val repo = repo()
        TerminalReport.expectEquals(feature, 2, ok(feature, "load") { repo.loadQueue() }.size)
        failed(feature, "no reason") { repo.decide("idr-1", IdentityDecision.APPROVE, "") }
        TerminalReport.expectEquals(feature, 1, ok(feature, "approve") { repo.decide("idr-1", IdentityDecision.APPROVE, "good reason") }.size)
        failed(feature, "again") { repo.decide("idr-1", IdentityDecision.APPROVE, "good reason") }
    }

    @Test
    fun emptyAndError() = runBlocking<Unit> {
        TerminalReport.expectTrue(feature, ok(feature, "empty") { repo(AdminScenario.EMPTY).loadQueue() }.isEmpty(), "empty")
        failed(feature, "error") { repo(AdminScenario.ERROR).loadQueue() }
    }
}
