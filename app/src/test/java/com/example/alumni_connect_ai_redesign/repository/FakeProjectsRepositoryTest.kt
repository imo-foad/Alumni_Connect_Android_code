package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.repository.FakeProjectsRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProjectScenario
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المشاريع المؤقتة: قراءة، إضافة، وحذف. */
class FakeProjectsRepositoryTest {

    private val feature = "FakeProjects"

    private fun repo(scenario: ProjectScenario = ProjectScenario.DEFAULT) =
        FakeProjectsRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun theSeedLoadsAndAddsAtTheTop() = runBlocking<Unit> {
        val repository = repo()
        val loaded = TerminalReport.expectSuccess(feature, repository.loadProjects())
        TerminalReport.expectEquals(feature, 2, loaded.size)

        val added = TerminalReport.expectSuccess(
            feature,
            repository.addProject("تطبيق مواعيد", "مشروع جانبي", "")
        )
        TerminalReport.expectEquals(feature, 3, added.size)
        TerminalReport.expectEquals(feature, "تطبيق مواعيد", added[0].title)
        TerminalReport.step(feature, "project added")
    }

    @Test
    fun deleteRemovesOnlyThatRow() = runBlocking<Unit> {
        val repository = repo()
        val before = TerminalReport.expectSuccess(feature, repository.loadProjects())
        val id = before.first().id

        val after = TerminalReport.expectSuccess(feature, repository.deleteProject(id))
        TerminalReport.expectTrue(feature, after.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "project deleted")
    }

    @Test
    fun aBlankTitleFails() = runBlocking<Unit> {
        TerminalReport.expectTrue(
            feature,
            repo().addProject("  ", "", "") is AppResult.Failure,
            "a blank title must fail"
        )
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun theEmptyScenarioHasNothing() = runBlocking<Unit> {
        val repository = repo(ProjectScenario.EMPTY)
        TerminalReport.expectTrue(
            feature,
            TerminalReport.expectSuccess(feature, repository.loadProjects()).isEmpty(),
            "empty scenario has no projects"
        )
        TerminalReport.step(feature, "empty")
    }

    @Test
    fun theErrorScenarioFailsReadsAndWrites() = runBlocking<Unit> {
        val repository = repo(ProjectScenario.ERROR)
        TerminalReport.expectTrue(feature, repository.loadProjects() is AppResult.Failure, "reads must fail")
        TerminalReport.expectTrue(feature, repository.addProject("X", "Y", "") is AppResult.Failure, "writes must fail")
        TerminalReport.step(feature, "error")
    }
}
