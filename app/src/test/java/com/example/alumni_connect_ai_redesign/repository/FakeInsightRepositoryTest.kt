package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository
import com.example.alumni_connect_ai_redesign.data.repository.InsightScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** تحليلات السوق — التحميل والفشل. */
class FakeInsightRepositoryTest {

    private val feature = "Insights"

    @Test
    fun defaultScenarioLoadsInsights() = runBlocking<Unit> {
        val repo = FakeInsightRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "loadInsights") { repo.loadInsights() }
        Unit
    }

    @Test
    fun emptyScenarioStillLoads() = runBlocking<Unit> {
        val repo = FakeInsightRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = InsightScenario.EMPTY
        )
        ok(feature, "loadInsights under EMPTY") { repo.loadInsights() }
        Unit
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeInsightRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = InsightScenario.ERROR
        )
        failed(feature, "loadInsights under ERROR") { repo.loadInsights() }
    }
}
