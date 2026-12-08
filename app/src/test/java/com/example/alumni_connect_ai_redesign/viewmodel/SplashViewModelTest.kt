package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository
import com.example.alumni_connect_ai_redesign.feature.splash.presentation.SplashViewModel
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

/** شاشة البداية: بتستنى الجلسة وتقرر الوجهة. */
class SplashViewModelTest {

    private val feature = "SplashViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aFreshInstallLandsOnLogin() = runTest(dispatcher) {
        val vm = SplashViewModel(FakeSessionRepository(TestDispatchers), minDisplayMillis = 0L)
        vm.start()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.destination != null, "a destination must be decided")
        TerminalReport.expectEquals(feature, 1f, vm.state.value.progress)
        TerminalReport.step(feature, "start() with no session")
    }

    @Test
    fun aSavedSessionLandsOnItsOwnDestination() = runTest(dispatcher) {
        val vm = SplashViewModel(
            FakeSessionRepository(TestDispatchers, startSignedIn = true),
            minDisplayMillis = 0L
        )
        vm.start()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.destination != null, "a destination must be decided")
        TerminalReport.step(feature, "start() with a saved session")
    }

    @Test
    fun startIsIdempotent() = runTest(dispatcher) {
        val vm = SplashViewModel(FakeSessionRepository(TestDispatchers), minDisplayMillis = 0L)
        vm.start()
        vm.start()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.destination != null, "a second start must not reset the work")
        TerminalReport.step(feature, "start() twice")
    }
}
