package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.feature.auth.presentation.LoginDestination
import com.example.alumni_connect_ai_redesign.feature.auth.presentation.LoginViewModel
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

/** الدخول: التحقق قبل الشبكة، والنجاح، وفشل كلمة المرور، وحفظ الجلسة. */
class LoginViewModelTest {

    private val feature = "LoginViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = LoginViewModel(
        authRepository = FakeAuthRepository(TestDispatchers, latencyMillis = 0L),
        sessionRepository = FakeSessionRepository(TestDispatchers)
    )

    @Test
    fun emptyFieldsAreRejectedBeforeTheRepository() = runTest(dispatcher) {
        val vm = viewModel()
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.identifierError != null, "an empty identifier must error")
        TerminalReport.expectTrue(feature, vm.state.value.passwordError != null, "an empty password must error")
        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "nothing must reach the network")
        TerminalReport.expectTrue(feature, vm.state.value.destination == null, "no navigation on invalid input")
        TerminalReport.step(feature, "submit with empty fields")
    }

    @Test
    fun aValidSignInSavesTheSessionAndNavigates() = runTest(dispatcher) {
        val session = FakeSessionRepository(TestDispatchers)
        val vm = LoginViewModel(
            authRepository = FakeAuthRepository(TestDispatchers, latencyMillis = 0L),
            sessionRepository = session
        )
        vm.onIdentifierChange("sara@example.com")
        vm.onPasswordChange(FakeAuthRepository.DEMO_PASSWORD)
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "submitting must settle")
        TerminalReport.expectEquals(feature, LoginDestination.FEED, vm.state.value.destination)
        TerminalReport.expectTrue(feature, vm.state.value.banner == null, "no banner on success")
        TerminalReport.expectTrue(
            feature,
            session.state.value is SessionState.Authenticated,
            "the session must be saved before navigating"
        )
        TerminalReport.step(feature, "submit -> destination FEED")
    }

    @Test
    fun aWrongPasswordShowsTheBannerAndStaysPut() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIdentifierChange("sara@example.com")
        vm.onPasswordChange("wrongpassword")
        vm.submit()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "submitting must settle")
        TerminalReport.expectTrue(feature, vm.state.value.banner != null, "a failed sign-in must show a banner")
        TerminalReport.expectTrue(feature, vm.state.value.destination == null, "no navigation on failure")
        TerminalReport.step(feature, "submit with a wrong password")
    }

    @Test
    fun dismissBannerClearsIt() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIdentifierChange("sara@example.com")
        vm.onPasswordChange("wrongpassword")
        vm.submit()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.banner != null, "the banner must be set first")

        vm.dismissBanner()
        TerminalReport.expectTrue(feature, vm.state.value.banner == null, "dismissBanner must clear it")
        TerminalReport.step(feature, "dismissBanner")
    }
}
