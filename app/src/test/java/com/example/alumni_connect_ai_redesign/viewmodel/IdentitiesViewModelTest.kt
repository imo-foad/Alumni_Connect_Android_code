package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeIdentityRepository
import com.example.alumni_connect_ai_redesign.data.repository.IdentityScenario
import com.example.alumni_connect_ai_redesign.feature.identities.presentation.IdentitiesEvent
import com.example.alumni_connect_ai_redesign.feature.identities.presentation.IdentitiesViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.flow.first

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الهويات: التحميل، التبديل، وحدث الانتقال للوحة. */
class IdentitiesViewModelTest {

    private val feature = "IdentitiesViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: IdentityScenario = IdentityScenario.DEFAULT) = IdentitiesViewModel(
        FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
    )

    @Test
    fun initLoadsTheIdentities() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.identities.isNotEmpty(), "identities must load")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun activatingAnIdentitySwitchesItAndEmitsOpenDashboard() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val target = vm.state.value.identities.first { it.id == "identity-student" }
        vm.activate(target.id)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSwitching, "switching must settle")
        TerminalReport.expectTrue(feature, vm.state.value.switchError == null, "no switch error on the happy path")
        TerminalReport.expectEquals(feature, 1, vm.state.value.identities.count { it.isActive })
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is IdentitiesEvent.OpenDashboard,
            "activate must emit OpenDashboard"
        )
        TerminalReport.step(feature, "activate -> OpenDashboard")
    }

    @Test
    fun noIdentitiesIsNotAnError() = runTest(dispatcher) {
        val vm = viewModel(IdentityScenario.NONE)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.identities.isEmpty(), "NONE must leave the list empty")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no identities is not an error")
        TerminalReport.step(feature, "load under NONE")
    }

    @Test
    fun failureSetsTheErrorAndRetryRepeats() = runTest(dispatcher) {
        val vm = viewModel(IdentityScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")

        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "retry against a broken backend still fails")
        TerminalReport.step(feature, "load under ERROR + retry")
    }
}
