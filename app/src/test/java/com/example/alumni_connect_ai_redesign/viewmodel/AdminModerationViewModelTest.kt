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

class AdminModerationViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminModerationViewModel"
    private fun vm(s: AdminScenario = AdminScenario.DEFAULT, saved: SavedStateHandle = SavedStateHandle()) =
        AdminModerationViewModel(FakeAdminModerationRepository(TestDispatchers, 0L, s), saved)

    @Test
    fun actionNeedsAValidReasonFirst() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 5, vm.state.value.queue.size)
        vm.startAction("rp-1", ModerationAction.HIDE)
        vm.confirm()
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, vm.state.value.reasonError)
        vm.onReason("abc")
        vm.confirm()
        TerminalReport.expectEquals(feature, ReasonError.TOO_SHORT, vm.state.value.reasonError)
        TerminalReport.expectEquals(feature, 5, vm.state.value.queue.size)
        vm.onReason("spam content")
        vm.confirm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 4, vm.state.value.queue.size)
        TerminalReport.expectEquals(feature, 3, vm.state.value.log.size)
        TerminalReport.expectEquals(feature, null, vm.state.value.pending)
        TerminalReport.expectTrue(feature, vm.events.first() is AdminModerationEvent.Acted, "acted")
    }

    @Test
    fun restoreFromTheLogNeedsAReasonToo() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onTab(ModerationTab.LOG)
        vm.startRestore("lg-1")
        vm.confirm()
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, vm.state.value.reasonError)
        vm.onReason("restored after appeal")
        vm.confirm()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is AdminModerationEvent.Restored, "restored")
        TerminalReport.expectTrue(feature, !vm.state.value.log.first { it.id == "lg-1" }.canRestore, "no longer restorable")
    }

    @Test
    fun switchingTabCancelsThePendingStep() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.startAction("rp-1", ModerationAction.DISMISS)
        vm.onTab(ModerationTab.LOG)
        TerminalReport.expectEquals(feature, null, vm.state.value.pending)
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(AdminScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
