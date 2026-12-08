package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.repository.FacultyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeFacultyRepository
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** دور عضو هيئة التدريس — الملف والمشاريع والاعتماد. */
class FakeFacultyRepositoryTest {

    private val feature = "Faculty"

    @Test
    fun defaultScenarioCoversProfileProjectsAndApproval() = runBlocking<Unit> {
        val repo = FakeFacultyRepository(TestDispatchers, latencyMillis = 0L)

        ok(feature, "loadProfile") { repo.loadProfile() }
        val page = ok(feature, "loadProjects") { repo.loadProjects(PageRequest.First) }
        TerminalReport.expectTrue(feature, page.items.isNotEmpty(), "default must carry projects")

        val target = page.items.first()
        val after = ok(feature, "approveProject(${target.id})") { repo.approveProject(target.id) }
        TerminalReport.expectTrue(
            feature,
            after.first { it.id == target.id }.status == FacultyProjectStatus.COMPLETED,
            "approveProject must come back with the project completed"
        )
    }

    @Test
    fun emptyScenarioReturnsNoProjects() = runBlocking<Unit> {
        val repo = FakeFacultyRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = FacultyScenario.EMPTY
        )
        val page = ok(feature, "loadProjects under EMPTY") { repo.loadProjects(PageRequest.First) }
        TerminalReport.expectTrue(feature, page.items.isEmpty(), "EMPTY must return no projects")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeFacultyRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = FacultyScenario.ERROR
        )
        failed(feature, "loadProfile under ERROR") { repo.loadProfile() }
        failed(feature, "loadProjects under ERROR") { repo.loadProjects(PageRequest.First) }
        failed(feature, "approveProject under ERROR") { repo.approveProject("proj-1") }
    }
}
