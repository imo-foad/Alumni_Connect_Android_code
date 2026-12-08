package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.core.security.JwtClaims
import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.runBlocking
import org.junit.Test

class OpportunityRemoteHelpersTest {

    private val feature = "OpportunityRemote"

    @Test
    fun jwtSubjectIsReadWithoutVerification() = TerminalReport.case(feature, "JwtClaims subject") {
        TerminalReport.expectEquals(feature, "user-uuid-1", JwtClaims.subject("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyLXV1aWQtMSIsInJvbGUiOiJhdXRoZW50aWNhdGVkIn0.sig"))
        TerminalReport.expectTrue(feature, JwtClaims.subject("not-a-jwt") == null, "no dots")
        TerminalReport.expectTrue(feature, JwtClaims.subject("a.@@@.c") == null, "bad base64")
        TerminalReport.expectTrue(feature, JwtClaims.subject("a.e30.c") == null, "no sub claim")
    }

    @Test
    fun postgresTimestampsKeepMillisecondPrecision() = TerminalReport.case(feature, "PostgresTimestamp") {
        TerminalReport.expectEquals(feature, 1798711200000L, PostgresTimestamp.parseMillis("2026-12-31T10:00:00+00:00"))
        TerminalReport.expectEquals(feature, 1798711200123L, PostgresTimestamp.parseMillis("2026-12-31T10:00:00.123456+00:00"))
        TerminalReport.expectEquals(feature, 1798711200500L, PostgresTimestamp.parseMillis("2026-12-31T10:00:00.5+00:00"))
        TerminalReport.expectEquals(feature, 1798711200000L, PostgresTimestamp.parseMillis("2026-12-31 10:00:00+00:00"))
        TerminalReport.expectTrue(feature, PostgresTimestamp.parseMillis(null) == null, "null")
        TerminalReport.expectTrue(feature, PostgresTimestamp.parseMillis("garbage") == null, "garbage")
    }

    @Test
    fun getAndDeleteEncodeTheQueryAndKeepHeaders() = runBlocking<Unit> {
        val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
        val transport = ScriptedTransport().respond(200, "[]").respond(204, "").respond(201, "")
        val api = ApiClient(config, transport) { "tok" }
        api.get("rest/v1/opportunities", mapOf("type" to "in.(JOB,INTERNSHIP)", "limit" to "5"))
        api.delete("rest/v1/saved_opportunities", mapOf("opportunity_id" to "eq.abc"))
        api.post("rest/v1/x", emptyMap(), extraHeaders = mapOf("Prefer" to "return=minimal"))
        val (get, delete, post) = transport.requests
        TerminalReport.expectEquals(feature, "GET", get.method)
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/opportunities?type=in.%28JOB%2CINTERNSHIP%29&limit=5",
            get.url
        )
        TerminalReport.expectTrue(feature, get.body == null, "GET has no body")
        TerminalReport.expectEquals(feature, "Bearer tok", get.headers["Authorization"])
        TerminalReport.expectEquals(feature, "anon-key", get.headers["apikey"])
        TerminalReport.expectEquals(feature, "DELETE", delete.method)
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/saved_opportunities?opportunity_id=eq.abc",
            delete.url
        )
        TerminalReport.expectEquals(feature, "return=minimal", post.headers["Prefer"])
        TerminalReport.step(feature, "GET, DELETE and extra headers")
    }
}
