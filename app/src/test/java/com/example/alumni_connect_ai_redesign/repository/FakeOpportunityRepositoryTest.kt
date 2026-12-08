package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeOpportunityRepository
import com.example.alumni_connect_ai_redesign.data.repository.OpportunityScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الفرص — القائمة والتفاصيل والحفظ. */
class FakeOpportunityRepositoryTest {

    private val feature = "Opportunities"

    @Test
    fun defaultScenarioCoversListDetailAndSave() = runBlocking<Unit> {
        val repo = FakeOpportunityRepository(TestDispatchers, latencyMillis = 0L)
        val list = ok(feature, "loadOpportunities") { repo.loadOpportunities() }
        TerminalReport.expectTrue(feature, list.isNotEmpty(), "default must carry opportunities")

        val first = list.first()
        ok(feature, "loadOpportunity(${first.id})") { repo.loadOpportunity(first.id) }
        val saved = ok(feature, "toggleSaved(${first.id})") { repo.toggleSaved(first.id) }
        TerminalReport.expectTrue(feature, saved.id == first.id, "toggleSaved must return the same opportunity")
    }

    @Test
    fun emptyScenarioReturnsNoOpportunities() = runBlocking<Unit> {
        val repo = FakeOpportunityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = OpportunityScenario.EMPTY
        )
        val list = ok(feature, "loadOpportunities under EMPTY") { repo.loadOpportunities() }
        TerminalReport.expectTrue(feature, list.isEmpty(), "EMPTY must return an empty list")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeOpportunityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = OpportunityScenario.ERROR
        )
        failed(feature, "loadOpportunities under ERROR") { repo.loadOpportunities() }
        failed(feature, "loadOpportunity under ERROR") { repo.loadOpportunity("op-1") }
        failed(feature, "toggleSaved under ERROR") { repo.toggleSaved("op-1") }
    }
}
