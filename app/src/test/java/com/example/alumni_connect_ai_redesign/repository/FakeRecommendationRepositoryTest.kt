package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.repository.FakeRecommendationRepository
import com.example.alumni_connect_ai_redesign.data.repository.RecommendationScenario
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** التوصيات — كل فلتر، والفاضي، والفشل. */
class FakeRecommendationRepositoryTest {

    private val feature = "Recommendations"

    @Test
    fun defaultScenarioLoadsEveryFilter() = runBlocking<Unit> {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        RecommendationFilter.entries.forEach { filter ->
            ok(feature, "loadRecommendations($filter)") {
                repo.loadRecommendations(filter, PageRequest.First)
            }
            Unit
        }
    }

    @Test
    fun emptyScenarioReturnsEmptyPage() = runBlocking<Unit> {
        val repo = FakeRecommendationRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = RecommendationScenario.EMPTY
        )
        val page = ok(feature, "loadRecommendations under EMPTY") {
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        }
        TerminalReport.expectTrue(feature, page.items.isEmpty(), "EMPTY must return no items")
        TerminalReport.expectTrue(feature, !page.hasMore, "EMPTY must not claim more pages")
    }

    @Test
    fun recordInteractionKeepsSignalsAndRejectsUnknownPicks() = runBlocking<Unit> {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val page = ok(feature, "loadRecommendations") {
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        }
        val id = page.items.first().id
        ok(feature, "recordInteraction(VIEW)") { repo.recordInteraction(id, RecommendationInteraction.VIEW) }
        ok(feature, "recordInteraction(DISMISS)") { repo.recordInteraction(id, RecommendationInteraction.DISMISS) }
        TerminalReport.expectEquals(
            feature,
            listOf(id to RecommendationInteraction.VIEW, id to RecommendationInteraction.DISMISS),
            repo.interactions
        )
        failed(feature, "recordInteraction(unknown pick)") {
            repo.recordInteraction("not-a-pick", RecommendationInteraction.VIEW)
        }
        TerminalReport.expectEquals(feature, 2, repo.interactions.size)
        TerminalReport.step(feature, "signals are kept, unknown picks rejected")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeRecommendationRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = RecommendationScenario.ERROR
        )
        failed(feature, "loadRecommendations under ERROR") {
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        }
    }
}
