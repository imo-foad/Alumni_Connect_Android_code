package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CredentialsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeProjectsRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProjectScenario
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialDialog
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialTab
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModel
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الإنجازات: التحميل، التبويبات، الإضافة، والحذف في التلاتة. */
class CredentialsViewModelTest {

    private val feature = "CredentialsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        credentials: CredentialsScenario = CredentialsScenario.DEFAULT,
        projects: ProjectScenario = ProjectScenario.DEFAULT
    ) = CredentialsViewModel(
        credentialsRepository = FakeCredentialsRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = credentials
        ),
        projectsRepository = FakeProjectsRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = projects
        )
    )

    @Test
    fun initLoadsTheThreeListsAndOpensOnProjects() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.expectEquals(feature, CredentialTab.PROJECTS, vm.state.value.tab)
        TerminalReport.expectEquals(feature, 2, vm.state.value.projects.size)
        TerminalReport.expectEquals(feature, 1, vm.state.value.certifications.size)
        TerminalReport.expectEquals(feature, 1, vm.state.value.courses.size)
        TerminalReport.step(feature, "init -> three lists, projects first")
    }

    @Test
    fun switchingTabsChangesWhatTheListShows() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectTab(CredentialTab.CERTIFICATIONS)
        TerminalReport.expectTrue(feature, vm.state.value.onCertifications, "the certificate tab is selected")
        TerminalReport.expectTrue(feature, !vm.state.value.isEmpty, "the certificate tab has a row")

        vm.selectTab(CredentialTab.COURSES)
        TerminalReport.expectTrue(feature, vm.state.value.onCourses, "the course tab is selected")
        TerminalReport.step(feature, "switch tabs")
    }

    @Test
    fun anEmptyProjectTabShowsTheEmptyState() = runTest(dispatcher) {
        val vm = viewModel(projects = ProjectScenario.EMPTY)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.onProjects, "projects tab is open")
        TerminalReport.expectTrue(feature, vm.state.value.isEmpty, "no projects -> empty state")
        TerminalReport.step(feature, "empty projects")
    }

    @Test
    fun addingACertificationPutsItFirst() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.certifications.size

        vm.openDialog(CredentialDialog.CERTIFICATION)
        TerminalReport.expectEquals(feature, CredentialDialog.CERTIFICATION, vm.state.value.dialog)

        vm.confirmCertification(listOf("Power BI", "Microsoft", "2026"))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, CredentialDialog.NONE, vm.state.value.dialog)
        TerminalReport.expectEquals(feature, before + 1, vm.state.value.certifications.size)
        TerminalReport.expectEquals(feature, "Power BI", vm.state.value.certifications[0].title)
        TerminalReport.step(feature, "add certification")
    }

    @Test
    fun addingAProjectPutsItFirst() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.projects.size

        vm.openDialog(CredentialDialog.PROJECT)
        vm.confirmProject(listOf("تطبيق مواعيد", "مشروع جانبي", "https://example.com"))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before + 1, vm.state.value.projects.size)
        TerminalReport.expectEquals(feature, "تطبيق مواعيد", vm.state.value.projects[0].title)
        TerminalReport.expectEquals(feature, "https://example.com", vm.state.value.projects[0].referenceUrl)
        TerminalReport.step(feature, "add project")
    }

    @Test
    fun deletingAProjectDropsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val id = vm.state.value.projects.first().id

        vm.deleteProject(id)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.projects.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "delete project")
    }

    @Test
    fun aBlankTitleIsRejectedBeforeAnyCall() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.certifications.size

        vm.confirmCertification(listOf("  ", "Microsoft", ""))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.certifications.size)
        TerminalReport.expectTrue(feature, vm.state.value.actionError != null, "the blank title must be reported")
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun theErrorScenarioSurfacesTheFailure() = runTest(dispatcher) {
        val vm = viewModel(projects = ProjectScenario.ERROR)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.error != null, "the load failure must be in state")
        TerminalReport.step(feature, "error")
    }
}
