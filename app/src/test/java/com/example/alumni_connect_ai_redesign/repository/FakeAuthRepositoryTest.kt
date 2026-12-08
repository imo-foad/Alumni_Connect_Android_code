package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الدخول والتسجيل والتأكيد — كل قاعدة في المستودع التجريبي لها حالة. */
class FakeAuthRepositoryTest {

    private val feature = "Auth"

    @Test
    fun signInSucceedsWithTheDemoPassword() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        val tokens = ok(feature, "signIn(valid)") {
            repo.signIn("sara@example.com", FakeAuthRepository.DEMO_PASSWORD)
        }
        TerminalReport.expectTrue(feature, tokens.accessToken.isNotBlank(), "a real access token must come back")
    }

    @Test
    fun signInFailsWithAWrongPassword() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        failed(feature, "signIn(wrong password)") { repo.signIn("sara@example.com", "wrong") }
    }

    @Test
    fun signInFailsOffline() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        failed(feature, "signIn(offline marker)") {
            repo.signIn("sara+${FakeAuthRepository.OFFLINE_MARKER}@example.com", FakeAuthRepository.DEMO_PASSWORD)
        }
    }

    @Test
    fun registerAcceptsAValidReferral() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        ok(feature, "register(valid referral)") { repo.register(request(referral = "SYNTH-1234")) }
        Unit
    }

    @Test
    fun registerRejectsAMissingReferral() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        failed(feature, "register(no referral)") { repo.register(request(referral = "")) }
        failed(feature, "register(bare prefix)") { repo.register(request(referral = "SYNTH-")) }
    }

    @Test
    fun registerRejectsATakenEmail() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        failed(feature, "register(taken email)") {
            repo.register(request(referral = "SYNTH-1234", email = "${FakeAuthRepository.TAKEN_MARKER}@example.com"))
        }
    }

    @Test
    fun verificationIsConfirmedUnlessTheAddressIsMarkedPending() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        val confirmed = ok(feature, "checkEmailVerification(confirmed)") {
            repo.checkEmailVerification("sara@example.com")
        }
        TerminalReport.expectTrue(feature, confirmed.status.name == "CONFIRMED", "default must be confirmed")

        val pending = ok(feature, "checkEmailVerification(pending)") {
            repo.checkEmailVerification("${FakeAuthRepository.PENDING_MARKER}@example.com")
        }
        TerminalReport.expectTrue(feature, pending.status.name == "PENDING", "the pending marker must stay pending")
    }

    @Test
    fun resendStopsAfterTheAttemptLimit() = runBlocking<Unit> {
        val repo = FakeAuthRepository(TestDispatchers, latencyMillis = 0L)
        val email = "sara@example.com"
        repeat(FakeAuthRepository.MAX_RESEND_ATTEMPTS) { attempt ->
            ok(feature, "resendVerificationEmail(attempt ${attempt + 1})") { repo.resendVerificationEmail(email) }
            Unit
        }
        failed(feature, "resendVerificationEmail(over the limit)") { repo.resendVerificationEmail(email) }
    }

    private fun request(referral: String, email: String = "new@example.com") = RegisterRequest(
        fullName = "طالب جديد",
        email = email,
        phone = "01000000000",
        password = "password123",
        referralCode = referral
    )
}
