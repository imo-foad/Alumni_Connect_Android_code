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

class AdminIdentitiesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminIdentitiesViewModel"
    private fun vm(s: AdminScenario = AdminScenario.DEFAULT) =
        AdminIdentitiesViewModel(FakeAdminIdentityReviewRepository(TestDispatchers, 0L, s), SavedStateHandle())

    @Test
    fun reasonIsRequiredThenDecisionAdvancesTheQueue() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, "idr-1", vm.state.value.current?.id)
        vm.submit()
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, vm.state.value.reasonError)
        vm.onDecision(IdentityDecision.REJECT)
        vm.onReason("not a graduate")
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, "idr-2", vm.state.value.current?.id)
        TerminalReport.expectTrue(feature, vm.events.first() is AdminIdentitiesEvent.Decided, "decided")
    }

    @Test
    fun emptyQueueHasNoCurrent() = runTest(dispatcher) {
        val vm = vm(AdminScenario.EMPTY)
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, null, vm.state.value.current)
    }
}
