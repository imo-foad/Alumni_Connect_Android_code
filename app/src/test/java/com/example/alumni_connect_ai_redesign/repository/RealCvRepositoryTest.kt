package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.CvContentReader
import com.example.alumni_connect_ai_redesign.data.repository.RealCvRepository
import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus
import com.example.alumni_connect_ai_redesign.domain.model.CvParseState
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealCvRepositoryTest {

    private val feature = "RealCv"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val cv0 = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val cv1 = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
    private val s1 = "10000000-0000-0000-0000-000000000001"
    private val s2 = "10000000-0000-0000-0000-000000000002"
    private val s3 = "10000000-0000-0000-0000-000000000003"
    private val s4 = "10000000-0000-0000-0000-000000000004"
    private val pdfBytes = "%PDF-1.4 sample".toByteArray()

    private val reader = object : CvContentReader {
        override fun read(source: String): ByteArray? = when (source) {
            "content://ok" -> pdfBytes
            "content://big" -> ByteArray(CvContentReader.MAX_BYTES + 1)
            "content://empty" -> ByteArray(0)
            else -> null
        }
    }

    private fun repo(transport: ScriptedTransport) = RealCvRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid },
        reader = reader,
        dispatchers = TestDispatchers,
        newId = { "12345678-aaaa-bbbb-cccc-dddddddddddd" }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    private val fileRows = """[
        {"id":"$cv1","storage_path":"$uid/12345678__My_CV.pdf","size_bytes":1500,"is_active":true,
         "parse_status":"PENDING","uploaded_at":"2026-12-04T10:00:00+00:00"},
        {"id":"$cv0","storage_path":"$uid/old.docx","size_bytes":1024,"is_active":false,
         "parse_status":"DONE","uploaded_at":"2026-11-01T10:00:00+00:00"}]"""

    @Test
    fun filesComeFromCvDocuments() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, fileRows)
        val files = TerminalReport.expectSuccess(feature, repo(transport).loadFiles())
        TerminalReport.expectEquals(feature, 2, files.size)
        TerminalReport.expectEquals(feature, "My_CV.pdf", files[0].fileName)
        TerminalReport.expectEquals(feature, 2, files[0].sizeKb)
        TerminalReport.expectEquals(feature, CvFileStatus.UNPARSED, files[0].status)
        TerminalReport.expectEquals(feature, "old.docx", files[1].fileName)
        TerminalReport.expectEquals(feature, 1, files[1].sizeKb)
        TerminalReport.expectEquals(feature, CvFileStatus.ACTIVE, files[1].status)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("order=uploaded_at.desc"), "newest first")
        TerminalReport.step(feature, "load files")
    }

    @Test
    fun uploadStoresTheObjectThenTheRowThenActivates() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """{"Key":"cv-documents/x"}""")
            .respond(201, """[{"id":"$cv1"}]""")
            .respond(200, "[]")
            .respond(200, """[{"id":"$cv1"}]""")
            .respond(200, fileRows)
        val files = TerminalReport.expectSuccess(
            feature,
            repo(transport).uploadCv("My CV.pdf", 2, "content://ok")
        )
        TerminalReport.expectEquals(feature, 2, files.size)
        val path = "$uid/12345678__My_CV.pdf"
        val storage = transport.requests[0]
        TerminalReport.expectEquals(feature, "POST", storage.method)
        TerminalReport.expectEquals(feature, base + "storage/v1/object/cv-documents/$path", storage.url)
        TerminalReport.expectEquals(feature, "application/pdf", storage.headers["Content-Type"])
        TerminalReport.expectEquals(feature, "false", storage.headers["x-upsert"])
        TerminalReport.expectTrue(feature, storage.bodyBytes?.contentEquals(pdfBytes) == true, "file bytes are sent")
        val insert = transport.requests[1]
        TerminalReport.expectEquals(feature, base + "rest/v1/cv_documents", insert.url)
        TerminalReport.expectEquals(feature, "return=representation", insert.headers["Prefer"])
        TerminalReport.expectEquals(
            feature,
            "{\"graduate_id\":\"$uid\",\"storage_path\":\"$path\",\"file_type\":\"pdf\",\"size_bytes\":${pdfBytes.size}}",
            insert.body
        )
        TerminalReport.expectEquals(feature, "PATCH", transport.requests[2].method)
        TerminalReport.expectTrue(feature, transport.requests[2].url.contains("is_active=eq.true"), "deactivate first")
        TerminalReport.expectEquals(feature, "{\"is_active\":false}", transport.requests[2].body.orEmpty())
        TerminalReport.expectTrue(feature, transport.requests[3].url.contains("id=eq.$cv1"), "activate the new one")
        TerminalReport.expectEquals(feature, "{\"is_active\":true}", transport.requests[3].body.orEmpty())
        TerminalReport.step(feature, "upload")

        val noSource = ScriptedTransport()
        TerminalReport.expectEquals(
            feature, AppError.Validation("cv_file_unreadable"), failureOf(repo(noSource).uploadCv("a.pdf", 1, null))
        )
        TerminalReport.expectEquals(
            feature, AppError.Validation("cv_file_unreadable"), failureOf(repo(noSource).uploadCv("a.pdf", 1, "content://missing"))
        )
        TerminalReport.expectEquals(
            feature, AppError.Validation("cv_file_unreadable"), failureOf(repo(noSource).uploadCv("a.pdf", 1, "content://empty"))
        )
        TerminalReport.expectEquals(
            feature, AppError.Validation("cv_file_type"), failureOf(repo(noSource).uploadCv("a.txt", 1, "content://ok"))
        )
        TerminalReport.expectEquals(
            feature, AppError.Validation("cv_too_large"), failureOf(repo(noSource).uploadCv("a.pdf", 1, "content://big"))
        )
        TerminalReport.expectEquals(feature, 0, noSource.requests.size)
        TerminalReport.step(feature, "bad files are rejected before any request")
    }

    @Test
    fun aFailedRowInsertRemovesTheUploadedObject() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "{}")
            .respond(409, """{"code":"23505","message":"duplicate"}""")
            .respond(200, "{}")
        val result = repo(transport).uploadCv("My CV.pdf", 2, "content://ok")
        TerminalReport.expectEquals(feature, AppError.Conflict("23505"), failureOf(result))
        TerminalReport.expectEquals(feature, 3, transport.requests.size)
        TerminalReport.expectEquals(feature, "DELETE", transport.requests[2].method)
        TerminalReport.expectTrue(feature, transport.requests[2].url.contains("storage/v1/object/cv-documents/$uid/"), "object url")
        TerminalReport.step(feature, "cleanup after failed insert")
    }

    @Test
    fun replaceUploadsActivatesAndDeletesTheOldOne() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "{}")
            .respond(201, """[{"id":"$cv1"}]""")
            .respond(200, "[]")
            .respond(200, """[{"id":"$cv1"}]""")
            .respond(200, """{"deleted":true,"cv_document_id":"$cv0","cleanup_queued":true}""")
            .respond(200, fileRows)
        TerminalReport.expectSuccess(feature, repo(transport).replaceCv(cv0, "New.pdf", 3, "content://ok"))
        val delete = transport.requests[4]
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/delete_cv_document", delete.url)
        TerminalReport.expectEquals(feature, "{\"p_cv_document_id\":\"$cv0\"}", delete.body)
        TerminalReport.step(feature, "replace")
    }

    @Test
    fun deleteUsesTheRpcAndReloads() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """{"deleted":true}""")
            .respond(200, "[]")
        val files = TerminalReport.expectSuccess(feature, repo(transport).deleteCv(cv0))
        TerminalReport.expectEquals(feature, 0, files.size)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/delete_cv_document", transport.requests[0].url)
        TerminalReport.expectEquals(
            feature, AppError.NotFound("cv_not_found"), failureOf(repo(ScriptedTransport()).deleteCv("not-a-uuid"))
        )
        TerminalReport.step(feature, "delete")
    }

    @Test
    fun analyzeCallsParseCvAndTreatsAlreadyParsedAsDone() = runBlocking<Unit> {
        val ok = ScriptedTransport().respond(200, """{"cv_document_id":"$cv1","status":"DONE","suggestions_count":4}""")
        TerminalReport.expectEquals(feature, cv1, TerminalReport.expectSuccess(feature, repo(ok).analyzeCv(cv1)))
        TerminalReport.expectEquals(feature, base + "functions/v1/parse-cv", ok.requests[0].url)
        TerminalReport.expectEquals(feature, "{\"cv_document_id\":\"$cv1\"}", ok.requests[0].body)

        val parsed = ScriptedTransport().respond(409, """{"error":"CV_ALREADY_PARSED"}""")
        TerminalReport.expectEquals(feature, cv1, TerminalReport.expectSuccess(feature, repo(parsed).analyzeCv(cv1)))

        val empty = ScriptedTransport().respond(422, """{"error":"CV_NO_TEXT_FOUND"}""")
        TerminalReport.expectEquals(feature, AppError.Validation("CV_NO_TEXT_FOUND"), failureOf(repo(empty).analyzeCv(cv1)))
        val busy = ScriptedTransport().respond(409, """{"error":"CV_ALREADY_PROCESSING"}""")
        TerminalReport.expectEquals(feature, AppError.Conflict("CV_ALREADY_PROCESSING"), failureOf(repo(busy).analyzeCv(cv1)))
        TerminalReport.step(feature, "analyze")
    }

    private val doc = """[{"id":"$cv1","storage_path":"$uid/12345678__My_CV.pdf"}]"""
    private val pending = """[
        {"id":"$s1","kind":"SKILL","status":"PENDING","payload":{"skill_id":"KOTLIN","matched_term":"Kotlin"}},
        {"id":"$s2","kind":"EXPERIENCE","status":"PENDING","payload":{"company_name":"Nile Labs","job_title":"Backend Intern",
          "start_date":"2024-01-01","end_date":"2024-08-31","is_current":false,"raw_text":"x","confidence":1}},
        {"id":"$s3","kind":"CERTIFICATION","status":"PENDING","payload":{"title":"AWS Cloud Practitioner","issuer":"AWS","issue_date":"2024-01-01","raw_text":"x","confidence":0.9}},
        {"id":"$s4","kind":"COURSE","status":"PENDING","payload":{"title":"Advanced TypeScript","issuer":"Coursera","raw_text":"x","confidence":0.9}}]"""

    @Test
    fun suggestionsDecisionsAndConfirm() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, doc).respond(200, pending)
            .respond(200, doc).respond(200, pending)
            .respond(200, doc).respond(200, pending)
            .respond(200, pending)
            .respond(200, """{"confirmed":1,"rejected":1}""")
        val repo = repo(transport)
        val set = TerminalReport.expectSuccess(feature, repo.loadSuggestions(cv1))
        TerminalReport.expectEquals(feature, "My_CV.pdf", set.fileName)
        TerminalReport.expectEquals(feature, 4, set.suggestions.size)
        TerminalReport.expectEquals(feature, CvSuggestionType.SKILL, set.suggestions[0].type)
        TerminalReport.expectEquals(feature, "Kotlin", set.suggestions[0].title)
        TerminalReport.expectEquals(feature, "Backend Intern", set.suggestions[1].title)
        TerminalReport.expectEquals(feature, "Nile Labs · 2024 - 2024", set.suggestions[1].detail)
        TerminalReport.expectEquals(feature, "AWS · 2024", set.suggestions[2].detail)
        TerminalReport.expectEquals(feature, CvSuggestionType.COURSE, set.suggestions[3].type)
        TerminalReport.expectEquals(feature, 4, set.pendingCount)
        TerminalReport.expectTrue(feature, transport.requests[1].url.contains("status=eq.PENDING"), "pending only")
        TerminalReport.step(feature, "suggestions")

        val afterFirst = TerminalReport.expectSuccess(
            feature, repo.decideSuggestion(cv1, s1, CvSuggestionDecision.ACCEPTED)
        )
        TerminalReport.expectEquals(feature, CvSuggestionDecision.ACCEPTED, afterFirst.suggestions[0].decision)
        TerminalReport.expectEquals(feature, 3, afterFirst.pendingCount)
        val afterSecond = TerminalReport.expectSuccess(
            feature, repo.decideSuggestion(cv1, s2, CvSuggestionDecision.REJECTED)
        )
        TerminalReport.expectEquals(feature, CvSuggestionDecision.ACCEPTED, afterSecond.suggestions[0].decision)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.REJECTED, afterSecond.suggestions[1].decision)
        TerminalReport.step(feature, "local decisions")

        val confirmed = TerminalReport.expectSuccess(feature, repo.confirmReview(cv1))
        TerminalReport.expectEquals(feature, 1, confirmed)
        val review = transport.requests[7]
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/review_cv_suggestions", review.url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_decisions\":[{\"id\":\"$s1\",\"status\":\"CONFIRMED\"},{\"id\":\"$s2\",\"status\":\"REJECTED\"}]}",
            review.body
        )
        TerminalReport.step(feature, "confirm review sends only decided items")

        val none = ScriptedTransport().respond(200, pending)
        TerminalReport.expectEquals(feature, 0, TerminalReport.expectSuccess(feature, repo(none).confirmReview(cv1)))
        TerminalReport.expectEquals(feature, 1, none.requests.size)
        val gone = ScriptedTransport().respond(200, "[]")
        TerminalReport.expectEquals(feature, AppError.NotFound("cv_not_found"), failureOf(repo(gone).loadSuggestions(cv1)))
        TerminalReport.step(feature, "nothing decided, missing file")
    }

    @Test
    fun parseStatesAndErrorCodesReachTheFileList() = runBlocking<Unit> {
        val rows = """[
            {"id":"$cv1","storage_path":"$uid/12345678__a.pdf","size_bytes":10,"parse_status":"FAILED",
             "error_message":"CV_NO_TEXT_FOUND","uploaded_at":"2026-12-04T10:00:00+00:00"},
            {"id":"$cv0","storage_path":"$uid/b.pdf","size_bytes":10,"parse_status":"PROCESSING",
             "error_message":null,"uploaded_at":"2026-12-03T10:00:00+00:00"},
            {"id":"$s1","storage_path":"$uid/c.pdf","size_bytes":10,"parse_status":"DONE",
             "uploaded_at":"2026-12-02T10:00:00+00:00"}]"""
        val files = TerminalReport.expectSuccess(feature, repo(ScriptedTransport().respond(200, rows)).loadFiles())
        TerminalReport.expectEquals(feature, CvParseState.FAILED, files[0].parseState)
        TerminalReport.expectEquals(feature, "CV_NO_TEXT_FOUND", files[0].errorCode)
        TerminalReport.expectEquals(feature, CvFileStatus.UNPARSED, files[0].status)
        TerminalReport.expectEquals(feature, CvParseState.PROCESSING, files[1].parseState)
        TerminalReport.expectEquals(feature, null, files[1].errorCode)
        TerminalReport.expectEquals(feature, CvParseState.DONE, files[2].parseState)
        TerminalReport.expectEquals(feature, CvFileStatus.ACTIVE, files[2].status)
        TerminalReport.step(feature, "parse states")
    }

    @Test
    fun openingAFileAsksForASignedUrl() = runBlocking<Unit> {
        val path = "$uid/12345678__My_CV.pdf"
        val transport = ScriptedTransport()
            .respond(200, doc)
            .respond(200, """{"signedURL":"/object/sign/cv-documents/$path?token=abc"}""")
        val url = TerminalReport.expectSuccess(feature, repo(transport).signedFileUrl(cv1))
        TerminalReport.expectEquals(feature, base + "storage/v1/object/sign/cv-documents/$path?token=abc", url)
        TerminalReport.expectEquals(feature, base + "storage/v1/object/sign/cv-documents/$path", transport.requests[1].url)
        TerminalReport.expectEquals(feature, "POST", transport.requests[1].method)
        TerminalReport.expectEquals(feature, "{\"expiresIn\":300}", transport.requests[1].body.orEmpty())

        val noKey = ScriptedTransport().respond(200, doc).respond(200, "{}")
        TerminalReport.expectEquals(feature, AppError.MalformedResponse, failureOf(repo(noKey).signedFileUrl(cv1)))
        TerminalReport.expectEquals(
            feature, AppError.NotFound("cv_not_found"), failureOf(repo(ScriptedTransport().respond(200, "[]")).signedFileUrl(cv1))
        )
        TerminalReport.step(feature, "signed url")
    }

    @Test
    fun anIncompleteExperienceCannotBeAccepted() = runBlocking<Unit> {
        val rows = """[{"id":"$s2","kind":"EXPERIENCE","status":"PENDING",
            "payload":{"job_title":"Backend Intern","start_date":"2024-01-01","raw_text":"x","confidence":0.5}}]"""
        val transport = ScriptedTransport().respond(200, doc).respond(200, rows)
        val repo = repo(transport)
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("CV_EXPERIENCE_NEEDS_REVIEW"),
            failureOf(repo.decideSuggestion(cv1, s2, CvSuggestionDecision.ACCEPTED))
        )
        val rejected = ScriptedTransport().respond(200, doc).respond(200, rows)
        val set = TerminalReport.expectSuccess(feature, repo(rejected).decideSuggestion(cv1, s2, CvSuggestionDecision.REJECTED))
        TerminalReport.expectEquals(feature, CvSuggestionDecision.REJECTED, set.suggestions[0].decision)
        TerminalReport.step(feature, "incomplete experience")
    }

    @Test
    fun aSkillLevelEditIsSentWithTheConfirmPayload() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, doc).respond(200, pending)
            .respond(200, doc).respond(200, pending)
            .respond(200, pending)
            .respond(200, """{"confirmed":1}""")
        val repo = repo(transport)

        val edited = TerminalReport.expectSuccess(
            feature, repo.editSuggestion(cv1, s1, CvSuggestionFields(level = SkillLevel.ADVANCED))
        )
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, edited.suggestions[0].fields.level)
        TerminalReport.expectEquals(feature, CvSuggestionDecision.PENDING, edited.suggestions[0].decision)
        TerminalReport.step(feature, "edit stores the level without accepting")

        TerminalReport.expectSuccess(feature, repo.decideSuggestion(cv1, s1, CvSuggestionDecision.ACCEPTED))
        val confirmed = TerminalReport.expectSuccess(feature, repo.confirmReview(cv1))
        TerminalReport.expectEquals(feature, 1, confirmed)
        val body = transport.requests[5].body.orEmpty()
        TerminalReport.expectTrue(
            feature,
            body.startsWith("{\"p_decisions\":[{\"id\":\"$s1\",\"status\":\"CONFIRMED\",\"payload\":{"),
            "an edited row carries a payload"
        )
        TerminalReport.expectTrue(feature, body.contains("\"skill_id\":\"KOTLIN\""), "original payload keys are kept")
        TerminalReport.expectTrue(feature, body.contains("\"level\":5"), "the edited level is sent")
        TerminalReport.step(feature, "confirm sends the merged payload")
    }

    @Test
    fun editSuggestionValidatesInput() = runBlocking<Unit> {
        val repo = repo(ScriptedTransport())
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("cv_fields_invalid"),
            failureOf(repo.editSuggestion(cv1, s1, CvSuggestionFields()))
        )
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("cv_not_found"),
            failureOf(repo.editSuggestion("bad-id", s1, CvSuggestionFields(level = SkillLevel.BEGINNER)))
        )
        // جولة ٣٤أ: المهارات بس اللي بتتعدّل.
        val transport = ScriptedTransport().respond(200, doc).respond(200, pending)
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("cv_fields_invalid"),
            failureOf(repo(transport).editSuggestion(cv1, s2, CvSuggestionFields(level = SkillLevel.BEGINNER)))
        )
        TerminalReport.step(feature, "edit validation")
    }

    @Test
    fun anExperienceEditFixesAnIncompleteRowAndIsSentOnConfirm() = runBlocking<Unit> {
        val rows = """[{"id":"$s2","kind":"EXPERIENCE","status":"PENDING",
            "payload":{"job_title":"Backend Intern","start_date":"2024-01-01","raw_text":"x","confidence":0.5}}]"""
        val transport = ScriptedTransport()
            .respond(200, doc).respond(200, rows)
            .respond(200, doc).respond(200, rows)
            .respond(200, rows)
            .respond(200, """{"confirmed":1}""")
        val repo = repo(transport)

        val edited = TerminalReport.expectSuccess(
            feature,
            repo.editSuggestion(
                cv1, s2,
                CvSuggestionFields(
                    title = "Backend Intern",
                    company = "Nile Labs",
                    startDate = "2024-01-01",
                    endDate = "2024-08-31"
                )
            )
        )
        TerminalReport.expectEquals(feature, "Nile Labs", edited.suggestions[0].fields.company)
        TerminalReport.expectEquals(feature, "Nile Labs · 2024 - 2024", edited.suggestions[0].detail)
        TerminalReport.step(feature, "edit fills the merged fields")

        TerminalReport.expectSuccess(feature, repo.decideSuggestion(cv1, s2, CvSuggestionDecision.ACCEPTED))
        TerminalReport.expectEquals(feature, 1, TerminalReport.expectSuccess(feature, repo.confirmReview(cv1)))
        val body = transport.requests[5].body.orEmpty()
        TerminalReport.expectTrue(feature, body.contains("\"payload\":{"), "an edited row carries a payload")
        TerminalReport.expectTrue(feature, body.contains("\"company_name\":\"Nile Labs\""), "the edited company is sent")
        TerminalReport.expectTrue(feature, body.contains("\"end_date\":\"2024-08-31\""), "the edited end date is sent")
        TerminalReport.expectTrue(feature, body.contains("\"is_current\":false"), "the current flag is sent")
        TerminalReport.step(feature, "confirm sends the merged experience payload")
    }

    @Test
    fun aCredentialWithoutATitleCannotBeAccepted() = runBlocking<Unit> {
        val rows = """[{"id":"$s3","kind":"CERTIFICATION","status":"PENDING",
            "payload":{"issuer":"AWS","raw_text":"aws cert","confidence":0.9}}]"""
        val transport = ScriptedTransport().respond(200, doc).respond(200, rows)
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("CV_CREDENTIAL_NEEDS_REVIEW"),
            failureOf(repo(transport).decideSuggestion(cv1, s3, CvSuggestionDecision.ACCEPTED))
        )
        TerminalReport.step(feature, "credential without a title is blocked")
    }
}
