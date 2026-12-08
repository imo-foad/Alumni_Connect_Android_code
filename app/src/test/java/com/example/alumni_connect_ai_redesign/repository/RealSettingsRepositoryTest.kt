package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealSettingsRepository
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الإعدادات الحقيقية: الخصوصية من hidden_fields، وطلب حذف الحساب. */
class RealSettingsRepositoryTest {

    private val feature = "RealSettings"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val requestId = "99999999-8888-7777-6666-555555555555"

    private val clock = object : AppClock {
        override fun nowEpochSeconds(): Long = 1_760_000_000L
    }

    private fun repo(transport: ScriptedTransport) = RealSettingsRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid },
        clock = clock
    )

    private fun graduate(hidden: String) =
        """[{"profile_id":"$uid","hidden_fields":$hidden}]"""

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun privacyComesFromHiddenFields() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, graduate("""["location","avatar_url"]"""))
        val privacy = TerminalReport.expectSuccess(feature, repo(transport).loadPrivacy())

        TerminalReport.expectEquals(feature, true, privacy.locationHidden)
        TerminalReport.expectEquals(feature, false, privacy.interestsHidden)
        TerminalReport.expectEquals(feature, false, privacy.workPreferencesHidden)
        TerminalReport.expectEquals(feature, true, privacy.photoHidden)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/graduate_profiles?"),
            "unexpected privacy URL " + transport.requests[0].url
        )
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("profile_id=eq.$uid"),
            "privacy read must filter by the caller id"
        )
        TerminalReport.step(feature, "privacy read")
    }

    @Test
    fun hidingOneFieldPatchesTheWholeArray() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, graduate("""["avatar_url"]"""))
            .respond(200, graduate("""["avatar_url","location"]"""))

        val privacy = TerminalReport.expectSuccess(
            feature,
            repo(transport).setPrivacy(PrivacySetting.LOCATION, true)
        )

        TerminalReport.expectEquals(feature, true, privacy.locationHidden)
        TerminalReport.expectEquals(feature, true, privacy.photoHidden)
        TerminalReport.expectTrue(
            feature,
            transport.requests[1].url.contains("rest/v1/graduate_profiles?profile_id=eq.$uid"),
            "patch must target the caller row"
        )
        TerminalReport.expectEquals(
            feature,
            """{"hidden_fields":["avatar_url","location"]}""",
            transport.requests[1].body.orEmpty()
        )
        TerminalReport.step(feature, "hide location")
    }

    @Test
    fun showingAFieldRemovesItFromTheArray() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, graduate("""["avatar_url","location"]"""))
            .respond(200, graduate("""["avatar_url"]"""))

        val privacy = TerminalReport.expectSuccess(
            feature,
            repo(transport).setPrivacy(PrivacySetting.LOCATION, false)
        )

        TerminalReport.expectEquals(feature, false, privacy.locationHidden)
        TerminalReport.expectEquals(
            feature,
            """{"hidden_fields":["avatar_url"]}""",
            transport.requests[1].body.orEmpty()
        )
        TerminalReport.step(feature, "show location")
    }

    @Test
    fun noGraduateRowMeansNoPrivacySettings() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[]")
        val failure = failureOf(repo(transport).loadPrivacy())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.Forbidden,
            "expected Forbidden, got " + failure
        )
        TerminalReport.expectEquals(
            feature,
            "GRADUATE_PROFILE_REQUIRED",
            (failure as AppError.Forbidden).code
        )
        TerminalReport.step(feature, "no graduate profile")
    }

    @Test
    fun deletionRequestRecordsTheRequestIdAndTheClientTime() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, """ "$requestId" """.trim())
        val request = TerminalReport.expectSuccess(feature, repo(transport).requestAccountDeletion())

        TerminalReport.expectEquals(feature, 1_760_000_000_000L, request.requestedAt.epochMillis)
        TerminalReport.expectEquals(
            feature,
            base + "rest/v1/rpc/request_account_deletion",
            transport.requests[0].url
        )
        TerminalReport.expectEquals(
            feature,
            """{"p_reason":null}""",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "deletion request")
    }

    @Test
    fun anOpenDeletionRequestStaysAConflict() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(409, """{"code":"PT409","message":"ACCOUNT_DELETION_ALREADY_OPEN"}""")
        val failure = failureOf(repo(transport).requestAccountDeletion())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.Conflict,
            "expected Conflict, got " + failure
        )
        TerminalReport.expectEquals(
            feature,
            "ACCOUNT_DELETION_ALREADY_OPEN",
            (failure as AppError.Conflict).code
        )
        TerminalReport.step(feature, "already open")
    }
}
