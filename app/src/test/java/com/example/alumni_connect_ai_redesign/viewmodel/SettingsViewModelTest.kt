package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.core.localization.AppLanguage
import com.example.alumni_connect_ai_redesign.data.repository.FakeSessionRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeSettingsRepository
import com.example.alumni_connect_ai_redesign.data.repository.SettingsScenario
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.feature.settings.presentation.SettingsDialog
import com.example.alumni_connect_ai_redesign.feature.settings.presentation.SettingsNotice
import com.example.alumni_connect_ai_redesign.feature.settings.presentation.SettingsViewModel
import com.example.alumni_connect_ai_redesign.testkit.FakeLanguagePreferences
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

/** الإعدادات: الخصوصية، اللغة، تسجيل الخروج، وطلب حذف الحساب. */
class SettingsViewModelTest {

    private val feature = "SettingsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        scenario: SettingsScenario = SettingsScenario.DEFAULT,
        session: FakeSessionRepository = FakeSessionRepository(TestDispatchers),
        language: FakeLanguagePreferences = FakeLanguagePreferences()
    ) = SettingsViewModel(
        settingsRepository = FakeSettingsRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario),
        languagePreferences = language,
        sessionRepository = session
    )

    @Test
    fun initLoadsThePrivacyPreferences() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.privacy != null, "privacy must be in state")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.step(feature, "init -> load")
    }

    @Test
    fun togglingPrivacySavesAndClearsThePendingRow() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.setPrivacy(PrivacySetting.LOCATION, true)
        advanceUntilIdle()

        TerminalReport.expectTrue(
            feature,
            vm.state.value.pending.isEmpty(),
            "the pending row must clear after the repository answers"
        )
        TerminalReport.expectTrue(
            feature,
            vm.state.value.privacy?.isHidden(PrivacySetting.LOCATION) == true,
            "the preference must be stored"
        )
        TerminalReport.expectEquals(feature, SettingsNotice.SAVED, vm.state.value.notice)
        TerminalReport.step(feature, "setPrivacy(LOCATION, true)")

        vm.onNoticeShown()
        TerminalReport.expectTrue(feature, vm.state.value.notice == null, "the notice must clear")
        TerminalReport.step(feature, "onNoticeShown")
    }

    @Test
    fun aFailingSaveReportsSaveFailed() = runTest(dispatcher) {
        val vm = viewModel(SettingsScenario.SAVE_FAILS)
        advanceUntilIdle()

        vm.setPrivacy(PrivacySetting.LOCATION, true)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.pending.isEmpty(), "the pending row must clear even on failure")
        TerminalReport.expectEquals(feature, SettingsNotice.SAVE_FAILED, vm.state.value.notice)
        TerminalReport.step(feature, "setPrivacy under ERROR")
    }

    @Test
    fun choosingALanguageWritesThePreference() = runTest(dispatcher) {
        val language = FakeLanguagePreferences()
        val vm = viewModel(language = language)
        advanceUntilIdle()

        vm.selectLanguage(AppLanguage.ARABIC)
        TerminalReport.expectEquals(feature, AppLanguage.ARABIC, language.language.value)
        TerminalReport.expectEquals(feature, 1, language.setCount)
        TerminalReport.step(feature, "selectLanguage(ARABIC)")
    }

    @Test
    fun signingOutClearsTheSession() = runTest(dispatcher) {
        val session = FakeSessionRepository(TestDispatchers, startSignedIn = true)
        val vm = viewModel(session = session)
        advanceUntilIdle()
        session.restore()

        vm.openDialog(SettingsDialog.SIGN_OUT)
        TerminalReport.expectEquals(feature, SettingsDialog.SIGN_OUT, vm.state.value.dialog)
        TerminalReport.step(feature, "openDialog(SIGN_OUT)")

        vm.confirmSignOut()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.signedOut, "the screen must be told to leave")
        TerminalReport.expectEquals(feature, SettingsDialog.NONE, vm.state.value.dialog)
        TerminalReport.expectTrue(
            feature,
            session.state.value is SessionState.SignedOut,
            "the session must be cleared"
        )
        TerminalReport.step(feature, "confirmSignOut")
    }

    @Test
    fun deletingTheAccountAsksTheRepository() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.openDialog(SettingsDialog.DELETE_ACCOUNT)
        vm.confirmDeleteAccount()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isSubmitting, "the request must settle")
        TerminalReport.expectEquals(feature, SettingsNotice.DELETE_REQUESTED, vm.state.value.notice)
        TerminalReport.expectEquals(feature, SettingsDialog.NONE, vm.state.value.dialog)
        TerminalReport.step(feature, "confirmDeleteAccount")

        vm.openDialog(SettingsDialog.DELETE_ACCOUNT)
        vm.dismissDialog()
        TerminalReport.expectEquals(feature, SettingsDialog.NONE, vm.state.value.dialog)
        TerminalReport.step(feature, "dismissDialog")
    }

    @Test
    fun deletingTheAccountSignsOutBecauseTheServerSuspendsIt() = runTest(dispatcher) {
        val session = FakeSessionRepository(TestDispatchers)
        val vm = viewModel(session = session)
        advanceUntilIdle()

        vm.confirmDeleteAccount()
        advanceUntilIdle()

        TerminalReport.expectTrue(
            feature,
            vm.state.value.signedOut,
            "a deletion request must sign the user out"
        )
        TerminalReport.expectTrue(
            feature,
            session.state.value is SessionState.SignedOut,
            "the session must be cleared"
        )
        TerminalReport.expectEquals(
            feature,
            SettingsNotice.DELETE_REQUESTED,
            vm.state.value.notice
        )
        TerminalReport.step(feature, "delete -> sign out")
    }
}
