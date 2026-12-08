package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.repository.CredentialsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الشهادات والدورات المؤقتة: قراءة، إضافة، وحذف. */
class FakeCredentialsRepositoryTest {

    private val feature = "FakeCredentials"

    private fun repo(scenario: CredentialsScenario = CredentialsScenario.DEFAULT) =
        FakeCredentialsRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun theSeedLoadsAndAddsAtTheTop() = runBlocking<Unit> {
        val repository = repo()
        val loaded = TerminalReport.expectSuccess(feature, repository.loadCertifications())
        TerminalReport.expectEquals(feature, 1, loaded.size)

        val added = TerminalReport.expectSuccess(
            feature,
            repository.addCertification("Power BI", "Microsoft", 2026)
        )
        TerminalReport.expectEquals(feature, 2, added.size)
        TerminalReport.expectEquals(feature, "Power BI", added[0].title)
        TerminalReport.expectEquals(feature, 2026, added[0].year)
        TerminalReport.step(feature, "certification added")
    }

    @Test
    fun deleteRemovesOnlyThatRow() = runBlocking<Unit> {
        val repository = repo()
        val before = TerminalReport.expectSuccess(feature, repository.loadCourses())
        val id = before.first().id

        val after = TerminalReport.expectSuccess(feature, repository.deleteCourse(id))
        TerminalReport.expectTrue(feature, after.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "course deleted")
    }

    @Test
    fun theEmptyScenarioHasNothing() = runBlocking<Unit> {
        val repository = repo(CredentialsScenario.EMPTY)
        TerminalReport.expectTrue(
            feature,
            TerminalReport.expectSuccess(feature, repository.loadCertifications()).isEmpty(),
            "empty scenario has no certifications"
        )
        TerminalReport.step(feature, "empty")
    }

    @Test
    fun theErrorScenarioFailsReadsAndWrites() = runBlocking<Unit> {
        val repository = repo(CredentialsScenario.ERROR)
        TerminalReport.expectTrue(
            feature,
            repository.loadCourses() is AppResult.Failure,
            "reads must fail"
        )
        TerminalReport.expectTrue(
            feature,
            repository.addCourse("X", "Y", null) is AppResult.Failure,
            "writes must fail"
        )
        TerminalReport.step(feature, "error")
    }
}
