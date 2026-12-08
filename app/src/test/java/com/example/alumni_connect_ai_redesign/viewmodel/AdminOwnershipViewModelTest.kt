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

class AdminOwnershipViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminOwnershipViewModel"
    private val id = "123e4567-e89b-42d3-a456-426614174000"
    private val other = "223e4567-e89b-42d3-a456-426614174000"
    private fun vm(kind: OwnershipKind = OwnershipKind.OWNER) =
        AdminOwnershipViewModel(FakeAdminOwnershipRepository(TestDispatchers, 0L), SavedStateHandle(), kind)

    @Test
    fun emptyFormShowsAllThreeErrors() = runTest(dispatcher) {
        val vm = vm()
        vm.submit()
        TerminalReport.expectEquals(feature, UserIdError.REQUIRED, vm.state.value.companyIdError)
        TerminalReport.expectEquals(feature, UserIdError.REQUIRED, vm.state.value.userIdError)
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, vm.state.value.reasonError)
    }

    @Test
    fun creatorTransferSucceeds() = runTest(dispatcher) {
        val vm = vm(OwnershipKind.CREATOR)
        vm.onCompanyId(id)
        vm.onNewUserId(other)
        vm.onReason("creator left the company")
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is AdminOwnershipEvent.Transferred, "transferred")
        TerminalReport.expectEquals(feature, "", vm.state.value.draft.companyId)
    }

    @Test
    fun unknownUserFails() = runTest(dispatcher) {
        val vm = vm()
        vm.onCompanyId(id)
        vm.onNewUserId(ADMIN_UNKNOWN_ID)
        vm.onReason("good reason here")
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.events.first() is AdminOwnershipEvent.Failed, "failed")
    }
}
