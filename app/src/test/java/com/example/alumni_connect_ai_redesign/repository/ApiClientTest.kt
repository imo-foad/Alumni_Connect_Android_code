package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.runBlocking
import org.junit.Test

class ApiClientTest {

    private val feature = "ApiClient"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private fun client(transport: ScriptedTransport, token: String? = null) =
        ApiClient(config, transport) { token }

    private suspend fun errorOf(api: ApiClient): TransportError {
        val failure = runCatching { api.post("x", emptyMap()) }.exceptionOrNull()
        return (failure as TransportFailure).error
    }

    @Test
    fun apikeyOnEveryRequestAndNoBearerForPublicCalls() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "{}").respond(200, "{}").respond(200, "{}")
        val api = client(transport, token = "session-token")
        api.post("auth/v1/token", mapOf("a" to 1))
        api.post("rest/v1/rpc/x", emptyMap(), ApiAuth.Session)
        api.post("functions/v1/y", emptyMap(), ApiAuth.Bearer("explicit"))
        val (publicCall, sessionCall, explicitCall) = transport.requests
        TerminalReport.expectTrue(feature, transport.requests.all { it.headers["apikey"] == "anon-key" }, "apikey")
        TerminalReport.step(feature, "apikey on all three requests")
        TerminalReport.expectTrue(feature, "Authorization" !in publicCall.headers, "public call has no Authorization")
        TerminalReport.expectEquals(feature, "Bearer session-token", sessionCall.headers["Authorization"])
        TerminalReport.expectEquals(feature, "Bearer explicit", explicitCall.headers["Authorization"])
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/auth/v1/token", publicCall.url)
        TerminalReport.expectEquals(feature, "{\"a\":1}", publicCall.body)
        TerminalReport.step(feature, "bearer rules")
    }

    @Test
    fun protectedCallWithoutATokenSendsNothing() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        val failure = runCatching { client(transport).post("x", emptyMap(), ApiAuth.Session) }.exceptionOrNull()
        TerminalReport.expectEquals(feature, TransportError.Unauthorized, (failure as TransportFailure).error)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "no token = Unauthorized, nothing sent")
    }

    @Test
    fun httpStatusesMapToTransportErrors() = runBlocking<Unit> {
        val cases = listOf(
            Triple(401, "{}", TransportError.Unauthorized),
            Triple(403, "{\"error_code\":\"ACCOUNT_UNAVAILABLE\"}", TransportError.Forbidden("ACCOUNT_UNAVAILABLE")),
            Triple(404, "{}", TransportError.NotFound(null)),
            Triple(408, "{}", TransportError.Timeout),
            Triple(409, "{\"code\":\"dup\"}", TransportError.Conflict("dup")),
            Triple(500, "oops", TransportError.Server(500)),
            Triple(503, "", TransportError.Server(503)),
            Triple(400, "{\"error\":\"bad\",\"error_code\":\"invalid_credentials\"}", TransportError.Validation("invalid_credentials")),
            Triple(422, "{\"error\":\"weak\"}", TransportError.Validation("weak"))
        )
        for ((status, body, expected) in cases) {
            val api = client(ScriptedTransport().respond(status, body))
            TerminalReport.expectEquals(feature, expected, errorOf(api))
            TerminalReport.step(feature, "status $status")
        }
    }

    @Test
    fun rateLimitHonoursRetryAfterHeaderThenBody() = runBlocking<Unit> {
        val header = client(ScriptedTransport().respond(429, "{}", mapOf("retry-after" to "12")))
        TerminalReport.expectEquals(feature, TransportError.RateLimited(12L), errorOf(header))
        val body = client(ScriptedTransport().respond(429, "{\"retry_after_seconds\":7}"))
        TerminalReport.expectEquals(feature, TransportError.RateLimited(7L), errorOf(body))
        TerminalReport.step(feature, "429 retry-after")
    }

    @Test
    fun malformedSuccessBodyIsAParseError() = runBlocking<Unit> {
        val api = client(ScriptedTransport().respond(200, "<html>"))
        TerminalReport.expectEquals(feature, TransportError.Parse, errorOf(api))
        val empty = client(ScriptedTransport().respond(204, "")).post("x", emptyMap())
        TerminalReport.expectTrue(feature, empty == null, "empty body is null")
        TerminalReport.step(feature, "parse error and empty body")
    }
}
