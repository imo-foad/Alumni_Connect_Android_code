package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.*
import com.example.alumni_connect_ai_redesign.domain.model.*
import com.example.alumni_connect_ai_redesign.feature.admin.presentation.*
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

class AdminPlatformJobsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminPlatformJobsViewModel"
    private fun vm(s: AdminScenario = AdminScenario.DEFAULT) =
        AdminPlatformJobsViewModel(FakeAdminPlatformJobRepository(TestDispatchers, 0L, s))

    @Test
    fun editOnlyForDraftAndCloseOnlyForPublished() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, !vm.state.value.canEdit && !vm.state.value.canClose, "nothing selected")
        vm.select("pj-1")
        TerminalReport.expectTrue(feature, vm.state.value.canEdit && !vm.state.value.canClose, "draft")
        vm.select("pj-2")
        TerminalReport.expectTrue(feature, !vm.state.value.canEdit && vm.state.value.canClose, "published")
    }

    @Test
    fun closingUpdatesTheList() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.select("pj-1")
        vm.closeSelected()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, PlatformJobStatus.DRAFT, vm.state.value.jobs.first { it.id == "pj-1" }.status)
        vm.select("pj-1")
        vm.select("pj-2")
        vm.closeSelected()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, PlatformJobStatus.CLOSED, vm.state.value.jobs.first { it.id == "pj-2" }.status)
        TerminalReport.expectTrue(feature, vm.events.first() is AdminPlatformJobsEvent.Closed, "closed")
    }
}
