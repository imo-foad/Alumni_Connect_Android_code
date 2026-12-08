package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FacultyScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeFacultyRepository
import com.example.alumni_connect_ai_redesign.domain.model.FacultyProjectStatus
import com.example.alumni_connect_ai_redesign.feature.faculty.presentation.FacultyProjectsViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** مشاريع التخرج: التحميل، حوار الاعتماد، والاعتماد نفسه. */
class FacultyProjectsViewModelTest {

    private val feature = "FacultyProjectsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: FacultyScenario = FacultyScenario.DEFAULT) = FacultyProjectsViewModel(
        FakeFacultyRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
    )

    @Test
    fun initLoadsTheProjects() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.projects.isNotEmpty(), "projects must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun theConfirmDialogOpensAndCloses() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val project = vm.state.value.projects.first()

        vm.requestApprove(project.id)
        TerminalReport.expectEquals(feature, project.id, vm.state.value.confirmProjectId)
        TerminalReport.step(feature, "requestApprove")

        vm.dismissConfirm()
        TerminalReport.expectTrue(feature, vm.state.value.confirmProjectId == null, "dismiss must clear the target")
        TerminalReport.step(feature, "dismissConfirm")
    }

    @Test
    fun confirmingApprovesTheProject() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val project = vm.state.value.projects.first()

        vm.requestApprove(project.id)
        vm.confirmApprove()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.approvingId == null, "the approving gate must clear")
        TerminalReport.expectTrue(feature, vm.state.value.notice != null, "a notice must be shown")
        TerminalReport.expectEquals(
            feature,
            FacultyProjectStatus.COMPLETED,
            vm.state.value.projects.first { it.id == project.id }.status
        )
        TerminalReport.step(feature, "confirmApprove")

        vm.onNoticeShown()
        TerminalReport.expectTrue(feature, vm.state.value.notice == null, "the notice must clear")
        TerminalReport.step(feature, "onNoticeShown")
    }

    @Test
    fun loadMoreAndFailureBehave() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.loadMore()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.isLoadingMore, "loadMore must settle")
        TerminalReport.step(feature, "loadMore")

        val failing = viewModel(FacultyScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, failing.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
