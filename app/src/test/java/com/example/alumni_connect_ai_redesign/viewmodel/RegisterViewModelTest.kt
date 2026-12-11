package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.data.session.PendingRegistrationStore
import com.example.alumni_connect_ai_redesign.feature.register.presentation.RegisterViewModel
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

/** التسجيل: كل حقل بيتحقق محليًا قبل الشبكة، والمعرّف لازم SYNTH-. */
class RegisterViewModelTest {

    private val feature = "RegisterViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = RegisterViewModel(
        authRepository = FakeAuthRepository(TestDispatchers, latencyMillis = 0L),
        pendingRegistrationStore = PendingRegistrationStore()
    )

    @Test
    fun emptyFormIsRejectedFieldByField() = runTest(dispatcher) {
        val vm = viewModel()
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.fullNameError != null, "the name must error")
        TerminalReport.expectTrue(feature, vm.state.value.emailError != null, "the email must error")
        TerminalReport.expectTrue(feature, vm.state.value.passwordError != null, "the password must error")
        TerminalReport.expectTrue(feature, vm.state.value.referralError != null, "the referral must error")
        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "nothing must reach the network")
        TerminalReport.expectTrue(feature, vm.state.value.destination == null, "no navigation on invalid input")
        TerminalReport.step(feature, "submit with an empty form")
    }

    @Test
    fun aFilledFormRegistersAndNavigates() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onFullNameChange("محمد فؤاد")
        vm.onEmailChange("new.student@example.com")
        vm.onPhoneChange("01000000000")
        vm.onPasswordChange(FakeAuthRepository.DEMO_PASSWORD)
        vm.onReferralChange("SYNTH-1234")
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "submitting must settle")
        TerminalReport.expectTrue(feature, vm.state.value.destination != null, "a successful register must navigate")
        TerminalReport.expectTrue(feature, vm.state.value.banner == null, "no banner on success")
        TerminalReport.step(feature, "submit -> destination")
    }

    @Test
    fun aTakenEmailShowsTheBanner() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onFullNameChange("محمد فؤاد")
        vm.onEmailChange("${FakeAuthRepository.TAKEN_MARKER}@example.com")
        vm.onPhoneChange("01000000000")
        vm.onPasswordChange(FakeAuthRepository.DEMO_PASSWORD)
        vm.onReferralChange("SYNTH-1234")
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "submitting must settle")
        TerminalReport.expectTrue(feature, vm.state.value.banner != null, "a taken email must show a banner")
        TerminalReport.expectTrue(feature, vm.state.value.destination == null, "no navigation on failure")
        TerminalReport.step(feature, "submit with a taken email")

        vm.dismissBanner()
        TerminalReport.expectTrue(feature, vm.state.value.banner == null, "dismissBanner must clear it")
        TerminalReport.step(feature, "dismissBanner")
    }
}
