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

class AdminPermissionsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val feature = "AdminPermissionsViewModel"
    private val id = "123e4567-e89b-42d3-a456-426614174000"
    private fun vm(saved: SavedStateHandle = SavedStateHandle()) =
        AdminPermissionsViewModel(FakeAdminPermissionRepository(TestDispatchers, 0L), saved)

    @Test
    fun invalidInputsShowBothErrors() = runTest(dispatcher) {
        val vm = vm()
        vm.grant()
        TerminalReport.expectEquals(feature, UserIdError.REQUIRED, vm.state.value.userIdError)
        TerminalReport.expectEquals(feature, ReasonError.REQUIRED, vm.state.value.reasonError)
        vm.onUserId("abc")
        vm.onReason("good reason")
        vm.grant()
        TerminalReport.expectEquals(feature, UserIdError.INVALID, vm.state.value.userIdError)
    }

    @Test
    fun grantRunsDirectlyAndClearsTheForm() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val vm = vm(saved)
        vm.onUserId(id)
        vm.onReason("new teaching assistant")
        TerminalReport.expectEquals(feature, id, saved.get<String>("grant_user_id"))
        vm.grant()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, AdminGrantAction.GRANT, (vm.events.first() as AdminPermissionsEvent.Done).action)
        TerminalReport.expectEquals(feature, "", vm.state.value.userId)
    }

    @Test
    fun revokeAsksForConfirmation() = runTest(dispatcher) {
        val vm = vm()
        vm.onUserId(id)
        vm.onReason("left the team")
        vm.revoke()
        TerminalReport.expectTrue(feature, vm.state.value.confirmingRevoke, "confirming")
        vm.dismissConfirm()
        TerminalReport.expectTrue(feature, !vm.state.value.confirmingRevoke, "dismissed")
        vm.revoke()
        vm.confirmRevoke()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, AdminGrantAction.REVOKE, (vm.events.first() as AdminPermissionsEvent.Done).action)
    }
}
