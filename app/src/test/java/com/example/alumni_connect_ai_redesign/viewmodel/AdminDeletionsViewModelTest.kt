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

class AdminDeletionsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminDeletionsViewModel"
    private fun vm(s: AdminScenario = AdminScenario.DEFAULT) =
        AdminDeletionsViewModel(FakeAdminDeletionRepository(TestDispatchers, 0L, s), SavedStateHandle())

    @Test
    fun shortNoteBlocksBothDecisions() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.select("del-1")
        vm.onNote("short")
        vm.requestDecision(DeletionDecision.APPROVE)
        TerminalReport.expectEquals(feature, ReasonError.TOO_SHORT, vm.state.value.noteError)
        TerminalReport.expectTrue(feature, !vm.state.value.confirming, "no confirm")
        vm.requestDecision(DeletionDecision.REJECT)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 2, vm.state.value.requests.size)
    }

    @Test
    fun approveAsksForConfirmationFirst() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.select("del-1")
        vm.onNote("verified by phone")
        vm.requestDecision(DeletionDecision.APPROVE)
        TerminalReport.expectTrue(feature, vm.state.value.confirming, "confirming")
        TerminalReport.expectEquals(feature, 2, vm.state.value.requests.size)
        vm.dismissConfirm()
        TerminalReport.expectTrue(feature, !vm.state.value.confirming, "dismissed")
        vm.requestDecision(DeletionDecision.APPROVE)
        vm.confirmApprove()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 1, vm.state.value.requests.size)
        TerminalReport.expectEquals(feature, DeletionDecision.APPROVE, (vm.events.first() as AdminDeletionsEvent.Decided).decision)
    }

    @Test
    fun rejectRunsWithoutConfirmation() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.select("del-2")
        vm.onNote("request is incomplete")
        vm.requestDecision(DeletionDecision.REJECT)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 1, vm.state.value.requests.size)
    }
}
