package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FakeAdminDeletionRepositoryTest {
    private val feature = "DeletionDecision"
    private fun repo(s: AdminScenario = AdminScenario.DEFAULT) = FakeAdminDeletionRepository(TestDispatchers, 0L, s)

    @Test
    fun noteNeedsEightCharacters() = runBlocking<Unit> {
        val repo = repo()
        TerminalReport.expectEquals(feature, 2, ok(feature, "load") { repo.loadRequests() }.size)
        failed(feature, "7 chars") { repo.decide("del-1", DeletionDecision.APPROVE, "1234567") }
        TerminalReport.expectEquals(feature, 1, ok(feature, "8 chars") { repo.decide("del-1", DeletionDecision.REJECT, "12345678") }.size)
    }

    @Test
    fun emptyAndError() = runBlocking<Unit> {
        TerminalReport.expectTrue(feature, ok(feature, "empty") { repo(AdminScenario.EMPTY).loadRequests() }.isEmpty(), "empty")
        failed(feature, "error") { repo(AdminScenario.ERROR).loadRequests() }
    }
}
