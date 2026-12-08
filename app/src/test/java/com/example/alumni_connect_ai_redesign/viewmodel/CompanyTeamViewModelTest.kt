package com.example.alumni_connect_ai_redesign.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.alumni_connect_ai_redesign.data.repository.CompanyTeamScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCompanyTeamRepository
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.MemberFieldError
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyTeamEvent
import com.example.alumni_connect_ai_redesign.feature.company.presentation.CompanyTeamViewModel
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

/** الفريق (٤٣ و٤٤): الإضافة للمالك، المسودة في SavedStateHandle، والقراءة فقط. */
class CompanyTeamViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val feature = "CompanyTeamViewModel"
    private val newId = "123e4567-e89b-42d3-a456-426614174000"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(scenario: CompanyTeamScenario = CompanyTeamScenario.DEFAULT, saved: SavedStateHandle = SavedStateHandle()) =
        CompanyTeamViewModel(FakeCompanyTeamRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario), saved)

    @Test
    fun ownerAddsByUuid() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onRoleChange(CompanyRole.VIEWER)
        vm.onUserIdChange(newId)
        vm.addMember()
        vm.addMember()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 4, vm.state.value.team?.members?.size)
        TerminalReport.expectTrue(feature, vm.events.first() is CompanyTeamEvent.MemberAdded, "added event")
        TerminalReport.expectEquals(feature, "", vm.state.value.draft.userId)
        TerminalReport.expectEquals(feature, CompanyRole.VIEWER, vm.state.value.draft.role)
        TerminalReport.step(feature, "add")
    }

    @Test
    fun invalidUuidBlocksTheCall() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onUserIdChange("abc")
        vm.addMember()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, setOf(MemberFieldError.USER_ID_INVALID), vm.state.value.fieldErrors)
        TerminalReport.expectEquals(feature, 3, vm.state.value.team?.members?.size)
    }

    @Test
    fun viewerCannotAddAndSeesTheLock() = runTest(dispatcher) {
        val vm = vm(CompanyTeamScenario.VIEWER)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.team?.canManage == false, "read-only")
        vm.onUserIdChange(newId)
        vm.addMember()
        advanceUntilIdle()
        TerminalReport.expectEquals(feature, 3, vm.state.value.team?.members?.size)
    }

    @Test
    fun draftIsKeptAndCleared() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val vm = vm(saved = saved)
        advanceUntilIdle()
        vm.onUserIdChange(newId)
        TerminalReport.expectEquals(feature, newId, saved.get<String>("member_user_id"))
        vm.clearDraft()
        TerminalReport.expectEquals(feature, "", vm.state.value.draft.userId)
    }

    @Test
    fun errorSurfaces() = runTest(dispatcher) {
        val vm = vm(CompanyTeamScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error")
    }
}
