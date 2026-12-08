package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.repository.RealAuthRepository
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.model.ResendOutcome
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

class RealAuthRepositoryTest {

    private val feature = "RealAuth"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val clock = FixedClock(1_000L)
    private val sessionJson =
        """{"access_token":"a1","refresh_token":"r1","token_type":"bearer","expires_in":3600,"user":{"app_metadata":{}}}"""
    private val digestJson =
        """{"access_token":"a1","refresh_token":"r1","expires_in":3600,"user":{"app_metadata":{"registration_synthetic_digest":"d"}}}"""

    private class RecordingDelegate : AuthRepository {
        var calls = 0
        override suspend fun signIn(identifier: String, password: String): AppResult<AccountTokens> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
        override suspend fun register(request: RegisterRequest): AppResult<Unit> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
        override suspend fun checkEmailVerification(email: String): AppResult<EmailVerification> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
        override suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
    }

    private fun repo(transport: ScriptedTransport, delegate: AuthRepository = RecordingDelegate()) =
        RealAuthRepository(ApiClient(config, transport) { "unused" }, clock, TestDispatchers, delegate)

    @Test
    fun emailSignInUsesThePasswordGrant() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, sessionJson)
        val result = repo(transport).signIn(" user@mail.com ", "secret1")
        val tokens = TerminalReport.expectSuccess(feature, result)
        TerminalReport.expectEquals(feature, AccountTokens("a1", "r1", 1_000L + 3_600L), tokens)
        val request = transport.requests.single()
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/auth/v1/token?grant_type=password", request.url)
        TerminalReport.expectEquals(feature, "{\"email\":\"user@mail.com\",\"password\":\"secret1\"}", request.body)
        TerminalReport.expectEquals(feature, "anon-key", request.headers["apikey"])
        TerminalReport.expectTrue(feature, "Authorization" !in request.headers, "sign-in sends no Authorization")
        TerminalReport.step(feature, "email grant, headers, expiry")
    }

    @Test
    fun egyptianMobileIsSentAsE164Phone() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, sessionJson)
        repo(transport).signIn("01012345678", "secret1")
        TerminalReport.expectEquals(
            feature,
            "{\"phone\":\"+201012345678\",\"password\":\"secret1\"}",
            transport.requests.single().body
        )
        TerminalReport.expectEquals(feature, "+201012345678", RealAuthRepository.toE164("+20 101 234 5678"))
        TerminalReport.expectEquals(feature, "+201012345678", RealAuthRepository.toE164("00201012345678"))
        TerminalReport.step(feature, "phone grant")
    }

    @Test
    fun wrongCredentialsBecomeUnauthorized() = runBlocking<Unit> {
        for (body in listOf(
            """{"error_code":"invalid_credentials","msg":"Invalid login credentials"}""",
            """{"error":"invalid_grant"}"""
        )) {
            val result = repo(ScriptedTransport().respond(400, body)).signIn("a@b.co", "secret1")
            TerminalReport.expectEquals(feature, AppResult.Failure(AppError.Unauthorized), result)
        }
        TerminalReport.step(feature, "invalid_credentials and invalid_grant")
    }

    @Test
    fun transportFailuresKeepTheirMeaning() = runBlocking<Unit> {
        val offline = repo(ScriptedTransport().fail(IOException("down"))).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.NoInternet), offline)
        val dns = repo(ScriptedTransport().fail(UnknownHostException("h"))).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.DnsFailure), dns)
        val server = repo(ScriptedTransport().respond(502, "")).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.ServerError(502)), server)
        val limited = repo(ScriptedTransport().respond(429, "{}", mapOf("retry-after" to "9"))).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.RateLimited(9L)), limited)
        TerminalReport.step(feature, "offline, dns, 5xx, 429")
    }

    @Test
    fun incompleteSessionIsMalformed() = runBlocking<Unit> {
        for (body in listOf("""{"access_token":"a1"}""", "[]", "{}", """{"refresh_token":"r"}""")) {
            val result = repo(ScriptedTransport().respond(200, body)).signIn("a@b.co", "secret1")
            TerminalReport.expectEquals(feature, AppResult.Failure(AppError.MalformedResponse), result)
        }
        TerminalReport.step(feature, "missing tokens")
    }

    @Test
    fun syntheticRegistrationIsFinalizedBeforeTokensAreReturned() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, digestJson).respond(200, "{}")
        val result = repo(transport).signIn("a@b.co", "secret1")
        TerminalReport.expectSuccess(feature, result)
        val finalize = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/functions/v1/finalize-registration", finalize.url)
        TerminalReport.expectEquals(feature, "Bearer a1", finalize.headers["Authorization"])
        TerminalReport.expectEquals(feature, "{}", finalize.body)
        TerminalReport.step(feature, "finalize success")

        val failing = ScriptedTransport().respond(200, digestJson).respond(500, "")
        val failed = repo(failing).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.ServerError(500)), failed)
        TerminalReport.step(feature, "finalize failure returns no tokens")
    }

    @Test
    fun verificationFlowsStayOnTheDelegate() = runBlocking<Unit> {
        val delegate = RecordingDelegate()
        val transport = ScriptedTransport()
        val repo = repo(transport, delegate)
        repo.checkEmailVerification("a@b.co")
        repo.resendVerificationEmail("a@b.co")
        TerminalReport.expectEquals(feature, 2, delegate.calls)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "verify and resend are still delegated")
    }
}
