package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealAcademicRepository
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** السجل الأكاديمي الحقيقي: صف RLS واحد، واسم البرنامج والمستوى الرقمي. */
class RealAcademicRepositoryTest {

    private val feature = "RealAcademic"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"

    private fun repo(transport: ScriptedTransport) = RealAcademicRepository(
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)
    )

    private val recordRow = """[{"department":"هندسة البرمجيات","major":"هندسة البرمجيات",
        "academic_track":"Software Engineering","academic_level":3,
        "gpa":3.42,"gpa_scale":4.0}]"""

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun theRealRowKeepsItsOwnTrackAndLevel() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, recordRow)
        val record = TerminalReport.expectSuccess(feature, repo(transport).loadAcademicRecord())

        TerminalReport.expectEquals(feature, "Software Engineering", record.trackName)
        TerminalReport.expectEquals(feature, 3, record.levelNumber)
        TerminalReport.expectEquals(feature, AcademicTrack.SCIENTIFIC, record.track)
        TerminalReport.expectEquals(feature, AcademicLevel.THIRD, record.level)
        TerminalReport.expectEquals(feature, 3.42, record.gpa)
        TerminalReport.expectEquals(feature, 4.0, record.gpaScale)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/student_academic_records?"),
            "unexpected academic URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "record read")
    }

    @Test
    fun anAccountWithoutARecordGetsNotFound() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[]")
        val failure = failureOf(repo(transport).loadAcademicRecord())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.NotFound,
            "expected NotFound, got " + failure
        )
        TerminalReport.expectEquals(
            feature,
            "ACADEMIC_RECORD_NOT_FOUND",
            (failure as AppError.NotFound).code
        )
        TerminalReport.step(feature, "no record")
    }

    @Test
    fun aServerErrorIsReported() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(500, "")
        val failure = failureOf(repo(transport).loadAcademicRecord())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.ServerError,
            "expected ServerError, got " + failure
        )
        TerminalReport.step(feature, "server error")
    }
}
