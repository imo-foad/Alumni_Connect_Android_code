package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.DemoAccount
import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeIdentityRepository
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.domain.model.EntryRules
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الديمو: بريد الدخول بيحدد الهوية الافتراضية. */
class DemoAccountTest {
    private val feature = "DemoAccount"

    @Test
    fun theRuleMapsEmailsToIdentities() {
        val cases = mapOf(
            "dr.ahmed@mans.edu.eg" to IdentityKind.FACULTY,
            "faculty@example.com" to IdentityKind.FACULTY,
            "doctor_sara@example.com" to IdentityKind.FACULTY,
            "admin@example.com" to IdentityKind.ADMIN,
            "company@example.com" to IdentityKind.COMPANY,
            "hr.nile@example.com" to IdentityKind.COMPANY,
            "student42@example.com" to IdentityKind.STUDENT,
            "andrew@example.com" to IdentityKind.GRADUATE,
            "01012345678" to IdentityKind.GRADUATE
        )
        cases.forEach { (email, kind) -> TerminalReport.expectEquals("$feature/$email", kind, DemoAccount.kindFor(email)) }
    }

    @Test
    fun signingInRemembersTheEmailForTheEntryOnlyOnce() = runBlocking<Unit> {
        val demo = DemoAccount()
        val auth = FakeAuthRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        val identities = FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        ok(feature, "signIn(admin)") { auth.signIn("admin@example.com", FakeAuthRepository.DEMO_PASSWORD) }
        val first = ok(feature, "entry after sign-in") { identities.loadAccountIdentities() }
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.ADMIN), EntryRules.resolve(first))
        val again = ok(feature, "entry without a new sign-in") { identities.loadAccountIdentities() }
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.ADMIN), EntryRules.resolve(again))
    }

    @Test
    fun aWrongPasswordDoesNotChangeTheEntry() = runBlocking<Unit> {
        val demo = DemoAccount()
        val auth = FakeAuthRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        val identities = FakeIdentityRepository(TestDispatchers, latencyMillis = 0L, demoAccount = demo)
        auth.signIn("admin@example.com", "wrong")
        val account = ok(feature, "entry") { identities.loadAccountIdentities() }
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.FACULTY), EntryRules.resolve(account))
    }
}
