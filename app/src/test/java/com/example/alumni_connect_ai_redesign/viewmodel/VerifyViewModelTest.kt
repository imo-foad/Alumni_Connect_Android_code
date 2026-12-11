package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository
import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifyMessage
import com.example.alumni_connect_ai_redesign.feature.verify.presentation.VerifyViewModel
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

/** تأكيد البريد: الفحص، إعادة الإرسال، وعدّاد المحاولات. */
class VerifyViewModelTest {

    private val feature = "VerifyViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(email: String = "sara@example.com") = VerifyViewModel(
        authRepository = FakeAuthRepository(TestDispatchers, latencyMillis = 0L),
        email = email,
        sessionRepository = FakeSessionRepository(TestDispatchers),
        pendingRegistrationStore = PendingRegistrationStore()
    )

    @Test
    fun initMasksTheEmail() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, "sara@example.com", vm.state.value.email)
        TerminalReport.expectTrue(feature, vm.state.value.maskedEmail.isNotBlank(), "the screen shows a masked email")
        TerminalReport.expectTrue(feature, vm.state.value.maskedEmail != "sara@example.com", "the address must be masked")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun checkingAConfirmedAddressNavigates() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.checkStatus()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isChecking, "the check must settle")
        TerminalReport.expectTrue(feature, vm.state.value.navigateToConfirmed, "a confirmed address must navigate")
        TerminalReport.step(feature, "checkStatus(confirmed)")
    }

    @Test
    fun checkingAPendingAddressStaysPut() = runTest(dispatcher) {
        val vm = viewModel("${FakeAuthRepository.PENDING_MARKER}@example.com")
        advanceUntilIdle()

        vm.checkStatus()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.navigateToConfirmed, "a pending address must not navigate")
        TerminalReport.expectEquals(feature, VerifyMessage.StillPending, vm.state.value.message)
        TerminalReport.step(feature, "checkStatus(pending)")
    }

    @Test
    fun resendingStartsTheCooldownAndCountsDown() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.resend()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isResending, "resending must settle")
        TerminalReport.expectEquals(feature, VerifyMessage.Resent, vm.state.value.message)
        TerminalReport.expectTrue(
            feature,
            vm.state.value.resendAttemptsLeft < 5,
            "an attempt must be spent"
        )
        TerminalReport.expectTrue(
            feature,
            vm.state.value.resendSecondsLeft >= 0,
            "the countdown must not go negative"
        )
        TerminalReport.step(feature, "resend")
    }
}
