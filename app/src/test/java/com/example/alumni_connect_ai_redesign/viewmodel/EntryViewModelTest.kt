package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.AccountEntryScenario
import com.example.alumni_connect_ai_redesign.data.repository.DemoAccount
import com.example.alumni_connect_ai_redesign.data.repository.FakeIdentityRepository
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.feature.entry.presentation.EntryEvent
import com.example.alumni_connect_ai_redesign.feature.entry.presentation.EntryViewModel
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

/** قرار الدخول: هوية واحدة -> صفحتها، أكتر -> الهويات، فشل -> إعادة محاولة. */
class EntryViewModelTest {

    private val feature = "EntryViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(entry: AccountEntryScenario) =
        EntryViewModel(FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, entry = entry))

    @Test
    fun demoAccountGoesStraightToTheFacultyHome() = runTest(dispatcher) {
        val vm = vm(AccountEntryScenario.SINGLE_DEFAULT)
        advanceUntilIdle()
        val event = vm.events.first() as EntryEvent.Go
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.FACULTY), event.destination)
        TerminalReport.step(feature, "single -> home")
    }

    @Test
    fun severalIdentitiesGoToTheIdentitiesScreen() = runTest(dispatcher) {
        val vm = vm(AccountEntryScenario.MULTIPLE)
        advanceUntilIdle()
        val event = vm.events.first() as EntryEvent.Go
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, event.destination)
        TerminalReport.step(feature, "several -> identities")
    }

    @Test
    fun failureShowsAnErrorAndRetryIsAvailable() = runTest(dispatcher) {
        val vm = vm(AccountEntryScenario.ERROR)
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "error must be in state")
        vm.retry()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.error != null, "still failing after retry")
        TerminalReport.step(feature, "error + retry")
    }

    private fun vmFor(email: String, entry: AccountEntryScenario = AccountEntryScenario.SINGLE_DEFAULT): EntryViewModel {
        val demo = DemoAccount()
        demo.signedInWith(email)
        return EntryViewModel(FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, entry = entry, demoAccount = demo))
    }

    @Test
    fun theEmailTypedAtSignInPicksTheEntryIdentity() = runTest(dispatcher) {
        listOf(
            "dr.sara@example.com" to IdentityKind.FACULTY,
            "admin@example.com" to IdentityKind.ADMIN,
            "hr@nile.com" to IdentityKind.COMPANY,
            "student1@example.com" to IdentityKind.STUDENT,
            "sara@example.com" to IdentityKind.GRADUATE
        ).forEach { (email, kind) ->
            val vm = vmFor(email)
            advanceUntilIdle()
            val event = vm.events.first() as EntryEvent.Go
            TerminalReport.expectEquals("$feature/$email", EntryDestination.Home(kind), event.destination)
            TerminalReport.step(feature, "$email -> $kind")
        }
    }

    @Test
    fun severalIdentitiesStillOpenThePickerWhateverTheEmail() = runTest(dispatcher) {
        val vm = vmFor("dr.sara@example.com", AccountEntryScenario.MULTIPLE)
        advanceUntilIdle()
        val event = vm.events.first() as EntryEvent.Go
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, event.destination)
        TerminalReport.step(feature, "multiple + email -> identities")
    }
}
