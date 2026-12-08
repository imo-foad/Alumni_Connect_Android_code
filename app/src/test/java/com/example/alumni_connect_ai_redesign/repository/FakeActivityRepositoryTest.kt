package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.ActivityScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeActivityRepository
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** سجل النشاط — ثلاث قوائم، وحالة فاضية، وفشل. */
class FakeActivityRepositoryTest {

    private val feature = "Activity"

    @Test
    fun defaultScenarioLoadsFeed() = runBlocking<Unit> {
        val repo = FakeActivityRepository(TestDispatchers, latencyMillis = 0L)
        val feed = ok(feature, "loadFeed") { repo.loadFeed() }
        TerminalReport.expectTrue(
            feature,
            feed.applications.isNotEmpty() || feed.registrations.isNotEmpty() || feed.saved.isNotEmpty(),
            "the default feed must carry at least one record"
        )
    }

    @Test
    fun emptyScenarioReturnsEmptyFeed() = runBlocking<Unit> {
        val repo = FakeActivityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ActivityScenario.EMPTY
        )
        val feed = ok(feature, "loadFeed under EMPTY") { repo.loadFeed() }
        TerminalReport.expectTrue(feature, feed.applications.isEmpty(), "applications must be empty")
        TerminalReport.expectTrue(feature, feed.registrations.isEmpty(), "registrations must be empty")
        TerminalReport.expectTrue(feature, feed.saved.isEmpty(), "saved must be empty")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeActivityRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = ActivityScenario.ERROR
        )
        failed(feature, "loadFeed under ERROR") { repo.loadFeed() }
    }
}
