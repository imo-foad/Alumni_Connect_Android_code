package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.repository.RealIdentityRepository
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.domain.model.EntryRules
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealIdentityRepositoryTest {

    private val feature = "RealIdentity"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private fun row(type: String, status: String) =
        """{"identity_type":"$type","status":"$status","verification_source":"admin","verified_at":"2026-11-12T09:00:00Z"}"""

    private fun repo(transport: ScriptedTransport, token: String? = "tok") =
        RealIdentityRepository(ApiClient(config, transport) { token }, TestDispatchers)

    @Test
    fun callsTheRpcWithTheSessionToken() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[" + row("STUDENT", "VERIFIED") + "]")
        repo(transport).loadIdentities()
        val request = transport.requests.single()
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/list_my_identities", request.url)
        TerminalReport.expectEquals(feature, "Bearer tok", request.headers["Authorization"])
        TerminalReport.expectEquals(feature, "anon-key", request.headers["apikey"])
        TerminalReport.expectEquals(feature, "{}", request.body)
        TerminalReport.step(feature, "rpc request")
    }

    @Test
    fun withoutASessionNothingIsSent() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        val result = repo(transport, token = null).loadIdentities()
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.Unauthorized), result)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "no token")
    }

    @Test
    fun onlyVerifiedKnownKindsAreKept() = runBlocking<Unit> {
        val body = "[" + listOf(
            row("STUDENT", "VERIFIED"), row("GRADUATE", "PENDING"),
            row("FACULTY", "REVOKED"), row("UNKNOWN", "VERIFIED"), row("STUDENT", "VERIFIED")
        ).joinToString(",") + "]"
        val list = TerminalReport.expectSuccess(feature, repo(ScriptedTransport().respond(200, body)).loadIdentities())
        TerminalReport.expectEquals(feature, listOf("identity-student"), list.map { it.id })
        TerminalReport.expectTrue(feature, list.single().isActive, "a single identity is the active one")
        TerminalReport.expectEquals(feature, "", list.single().program)
        TerminalReport.step(feature, "filtering and single active")
    }

    @Test
    fun singleIdentityEntersHomeDirectly() = runBlocking<Unit> {
        val body = "[" + row("FACULTY", "VERIFIED") + "]"
        val account = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, body)).loadAccountIdentities()
        )
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.FACULTY), EntryRules.resolve(account))
        TerminalReport.expectEquals(feature, "identity-faculty", account.defaultIdentityId)
        TerminalReport.step(feature, "entry: single identity")
    }

    @Test
    fun twoIdentitiesNeedAChoiceAndActivationIsLocal() = runBlocking<Unit> {
        val body = "[" + row("STUDENT", "VERIFIED") + "," + row("GRADUATE", "VERIFIED") + "]"
        val transport = ScriptedTransport().respond(200, body).respond(200, body).respond(200, body).respond(200, body)
        val repo = repo(transport)

        val before = TerminalReport.expectSuccess(feature, repo.loadAccountIdentities())
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, EntryRules.resolve(before))
        TerminalReport.expectEquals(feature, null, before.defaultIdentityId)

        val activated = TerminalReport.expectSuccess(feature, repo.activateIdentity("identity-graduate"))
        TerminalReport.expectEquals(feature, listOf("identity-graduate"), activated.filter { it.isActive }.map { it.id })

        val after = TerminalReport.expectSuccess(feature, repo.loadAccountIdentities())
        TerminalReport.expectEquals(feature, "identity-graduate", after.defaultIdentityId)

        val unknown = repo.activateIdentity("identity-admin")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(RealIdentityRepository.IDENTITY_NOT_FOUND_CODE)),
            unknown
        )
        TerminalReport.step(feature, "two identities, local activation")

        repo.reset()
        transport.respond(200, body)
        val reset = TerminalReport.expectSuccess(feature, repo.loadIdentities())
        TerminalReport.expectTrue(feature, reset.none { it.isActive }, "reset clears the active identity")
        TerminalReport.step(feature, "reset on sign-out")
    }

    @Test
    fun badShapesAndServerErrors() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.MalformedResponse),
            repo(ScriptedTransport().respond(200, "{}")).loadIdentities()
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.ServerError(500)),
            repo(ScriptedTransport().respond(500, "")).loadIdentities()
        )
        val empty = TerminalReport.expectSuccess(feature, repo(ScriptedTransport().respond(200, "[]")).loadIdentities())
        TerminalReport.expectTrue(feature, empty.isEmpty(), "no verified identity = empty list")
        TerminalReport.step(feature, "malformed, 5xx, empty")
    }
}
