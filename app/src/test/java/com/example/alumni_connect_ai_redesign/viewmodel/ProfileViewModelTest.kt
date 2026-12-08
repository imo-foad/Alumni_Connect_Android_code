package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeProfileRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProfileScenario
import com.example.alumni_connect_ai_redesign.feature.profile.presentation.ProfileViewModel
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

/** رأس الملف الشخصي — قراءة فقط. */
class ProfileViewModelTest {

    private val feature = "ProfileViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initLoadsTheProfile() = runTest(dispatcher) {
        val vm = ProfileViewModel(FakeProfileRepository(TestDispatchers, latencyMillis = 0L))
        vm.load()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.profile != null, "the profile must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun theHiddenPhotoScenarioKeepsThePhotoHidden() = runTest(dispatcher) {
        val vm = ProfileViewModel(
            FakeProfileRepository(TestDispatchers, latencyMillis = 0L, scenario = ProfileScenario.HIDDEN_PHOTO)
        )
        vm.load()
        advanceUntilIdle()

        TerminalReport.expectTrue(
            feature,
            vm.state.value.profile?.photoVisible == false,
            "HIDDEN_PHOTO must reach the screen state"
        )
        TerminalReport.step(feature, "load under HIDDEN_PHOTO")
    }

    @Test
    fun failureSetsTheError() = runTest(dispatcher) {
        val vm = ProfileViewModel(
            FakeProfileRepository(TestDispatchers, latencyMillis = 0L, scenario = ProfileScenario.ERROR)
        )
        vm.load()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "a failure must land in state.error")
        TerminalReport.step(feature, "load under ERROR")
    }
}
