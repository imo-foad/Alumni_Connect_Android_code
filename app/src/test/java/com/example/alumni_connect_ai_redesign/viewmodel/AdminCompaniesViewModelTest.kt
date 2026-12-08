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

class AdminCompaniesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminCompaniesViewModel"
    private fun vm(s: AdminScenario = AdminScenario.DEFAULT, saved: SavedStateHandle = SavedStateHandle()) =
        AdminCompaniesViewModel(FakeAdminCompanyReviewRepository(TestDispatchers, 0L, s), saved)

    @Test
    fun counterCyclesThroughTheQueue() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 3, vm.state.value.queue.size)
        vm.next(); vm.next(); vm.next()
        TerminalReport.expectEquals(feature, 0, vm.state.value.index)
    }

    @Test
    fun emptyReasonBlocksTheDecision() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, vm.state.value.reasonError)
        TerminalReport.expectEquals(feature, 3, vm.state.value.queue.size)
    }

    @Test
    fun decisionRemovesTheCompanyAndClearsTheReason() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val vm = vm(saved = saved)
        advanceUntilIdle()
        vm.onDecision(CompanyDecision.REJECT)
        vm.onReason("documents missing")
        TerminalReport.expectEquals(feature, "documents missing", saved.get<String>("company_reason"))
        vm.submit(); vm.submit()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 2, vm.state.value.queue.size)
        TerminalReport.expectTrue(feature, vm.events.first() is AdminCompaniesEvent.Decided, "decided")
        TerminalReport.expectEquals(feature, "", vm.state.value.reason)
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(AdminScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
