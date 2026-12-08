#!/usr/bin/env python3
"""
Round 33: CV files (Storage upload, replace, delete), parse-cv analysis, suggestions review and
confirm, all against the local Supabase backend.

Run from the project root (the folder that contains `app/`), AFTER round 32:
    python3 round33_real_cv.py

Idempotent. Static edit only: nothing compiled, nothing tested.
No new dependencies. Screens, ViewModels and repository interfaces are untouched
(small exception, see README: the CV picker now passes the picked file's URI through an optional
parameter so the bytes can be uploaded).
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

if not os.path.isdir("app/src/main"):
    sys.exit("run this from the project root (the folder that contains app/)")
if not os.path.exists(MAIN + "/data/repository/RealProfileRepository.kt"):
    sys.exit("round 32 is not applied here: run round32_real_profile_notifications_insights.py first")

changed = []


def put(path, content):
    content = content.lstrip("\n")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.exists(path) and open(path, encoding="utf-8").read() == content:
        print("same     " + path)
        return
    open(path, "w", encoding="utf-8").write(content)
    changed.append(path)
    print("wrote    " + path)


def patch(path, marker, pairs):
    if not os.path.exists(path):
        print("MISSING  " + path + "  (skipped)")
        return
    text = open(path, encoding="utf-8").read()
    if marker in text:
        print("already  " + path)
        return
    for old, new in pairs:
        if old not in text:
            sys.exit("PATCH FAILED: anchor not found in " + path + ":\n" + old)
        text = text.replace(old, new, 1)
    open(path, "w", encoding="utf-8").write(text)
    changed.append(path)
    print("patched  " + path)




# ----------------------------------------------------------------- binary upload plumbing
patch(MAIN + "/core/network/HttpTransport.kt", "val bodyBytes", [
    ("    val headers: Map<String, String>,\n    val body: String?\n)",
     "    val headers: Map<String, String>,\n    val body: String?,\n    /** جسم ثنائي (رفع ملف). لو موجود بيتبعت بدل [body]. */\n    val bodyBytes: ByteArray? = null\n)"),
    ("            val body = request.body\n            if (body != null) {\n                connection.doOutput = true\n                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }\n            }\n",
     "            val payload = request.bodyBytes ?: request.body?.toByteArray(Charsets.UTF_8)\n            if (payload != null) {\n                connection.doOutput = true\n                connection.setFixedLengthStreamingMode(payload.size)\n                connection.outputStream.use { it.write(payload) }\n            }\n"),
])

patch(MAIN + "/core/network/ApiClient.kt", "suspend fun upload(", [
    ("    private fun queryString(query: Map<String, String>): String {",
     '''    /** رفع ملف ثنائي (Storage). [contentType] بيحل محل `application/json`. */
    suspend fun upload(
        path: String,
        bytes: ByteArray,
        contentType: String,
        auth: ApiAuth = ApiAuth.Session,
        extraHeaders: Map<String, String> = emptyMap()
    ): Any? = request("POST", path, null, auth, extraHeaders + ("Content-Type" to contentType), bytes)

    private fun queryString(query: Map<String, String>): String {'''),
    ("        extraHeaders: Map<String, String>\n    ): Any? {\n        val headers = linkedMapOf(",
     "        extraHeaders: Map<String, String>,\n        bodyBytes: ByteArray? = null\n    ): Any? {\n        val headers = linkedMapOf("),
    ("HttpRequest(method, config.urlFor(path), headers, body?.let { MiniJson.write(it) })",
     "HttpRequest(method, config.urlFor(path), headers, body?.let { MiniJson.write(it) }, bodyBytes)"),
])

patch(MAIN + "/data/remote/BackendGateway.kt", "suspend fun upload(", [(
    "    /** DELETE بفلتر. */",
    '''    /** INSERT ويرجّع الصف اللي اتكتب (`Prefer: return=representation`). */
    suspend fun insertReturning(path: String, body: Map<String, Any?>): AppResult<Map<String, Any?>> {
        val value = when (
            val raw = apiCall(dispatchers) {
                api.post(path, body, ApiAuth.Session, mapOf("Prefer" to "return=representation"))
            }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val row = AppRows.rows(value)?.firstOrNull() ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(row)
    }

    /** رفع ملف لـ Supabase Storage (`storage/v1/object/<bucket>/<path>`). */
    suspend fun upload(path: String, bytes: ByteArray, contentType: String): AppResult<Unit> {
        return when (
            val raw = apiCall(dispatchers) {
                api.upload(path, bytes, contentType, ApiAuth.Session, mapOf("x-upsert" to "false"))
            }
        ) {
            is AppResult.Failure -> AppResult.Failure(raw.error)
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    /** DELETE بفلتر. */''')])

put(MAIN + "/data/remote/CvContentReader.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote

/**
 * بيقرا محتوى الملف اللي المستخدم اختاره. [source] مرجع معتم جاي من الشاشة (في أندرويد
 * هو Uri كنص)، فطبقة البيانات والدومين مش بيعرفوا حاجة عن Android.
 * بيرجّع null لو الملف مش مقروء. التنفيذ مسموح يرمي استثناء: المستودع بيمسكه.
 */
interface CvContentReader {
    fun read(source: String): ByteArray?

    companion object {
        /** حد bucket `cv-documents` (٥ ميجا). */
        const val MAX_BYTES = 5 * 1024 * 1024
    }
}
''')

put(MAIN + "/core/platform/ContentResolverCvReader.kt", r'''
package com.example.alumni_connect_ai_redesign.core.platform

import android.content.Context
import android.net.Uri
import com.example.alumni_connect_ai_redesign.data.remote.CvContentReader
import java.io.ByteArrayOutputStream

/**
 * قراءة ملف السيرة من الـ Uri اللي رجّعه منتقي الملفات (ContentResolver).
 * بيقرا لحد حد الـ bucket + شوية؛ لو الملف أكبر المستودع هو اللي بيرفضه بكود `cv_too_large`.
 */
class ContentResolverCvReader(context: Context) : CvContentReader {
    private val resolver = context.applicationContext.contentResolver

    override fun read(source: String): ByteArray? {
        val stream = resolver.openInputStream(Uri.parse(source)) ?: return null
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_BYTES)
            while (out.size() <= CvContentReader.MAX_BYTES) {
                val count = input.read(buffer)
                if (count < 0) break
                out.write(buffer, 0, count)
            }
            return out.toByteArray()
        }
    }

    private companion object {
        const val BUFFER_BYTES = 8 * 1024
    }
}
''')

# ----------------------------------------------------------------------- mapper
put(MAIN + "/data/mapper/CvRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvFileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionDto
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision

/**
 * صفوف `cv_documents` و`cv_suggestions` إلى DTOs السيرة (بعدها [CvMapper]).
 *
 * - الحالة: `parse_status = DONE` = "active"، غير كده "unparsed" (استنتاج من شارتي الإطار ٢١).
 * - اسم الملف الظاهر من `storage_path` (`<uid>/<8 حروف>__<الاسم>`): الجزء بعد `__`.
 * - الاقتراحات: SKILL و EXPERIENCE و CERTIFICATION و COURSE (زي `parse-cv`). بنعرض
 *   اللي لسه PENDING بس، والقرار المحلي (قبول/رفض) بيتطبّق فوقها لحد "تأكيد المراجعة".
 */
object CvRowMapper {
    const val FILE_SELECT = "id,storage_path,size_bytes,is_active,parse_status,error_message,uploaded_at"
    const val SUGGESTION_SELECT = "id,kind,payload,status"
    private const val NAME_SEPARATOR = "__"
    private const val MAX_NAME_LENGTH = 80

    fun file(row: Map<String, Any?>): CvFileDto? {
        val id = AppRows.text(row, "id") ?: return null
        val path = AppRows.text(row, "storage_path") ?: return null
        val uploaded = AppRows.millis(row, "uploaded_at") ?: return null
        val bytes = AppRows.number(row, "size_bytes") ?: 0L
        return CvFileDto(
            id = id,
            file_name = displayName(path),
            size_kb = ((bytes + 1023L) / 1024L).coerceAtLeast(1L).toInt(),
            uploaded_at = Iso8601.format(uploaded),
            status = if (AppRows.text(row, "parse_status") == "DONE") "active" else "unparsed",
            parse_state = AppRows.text(row, "parse_status"),
            error_code = if (AppRows.text(row, "parse_status") == "FAILED") AppRows.text(row, "error_message") else null
        )
    }

    private val ISO_DATE = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    /**
     * Server rule for confirming a suggestion (rpc/review_cv_suggestions): an EXPERIENCE needs company,
     * title and start date (plus end date unless it is the current job, and end not before start).
     * Other kinds only need to be shown, so they pass.
     */
    fun canConfirm(row: Map<String, Any?>): Boolean {
        if (AppRows.text(row, "kind") != "EXPERIENCE") return true
        val payload = MiniJson.asObject(row["payload"]) ?: return false
        if (AppRows.text(payload, "company_name").isNullOrBlank()) return false
        if (AppRows.text(payload, "job_title").isNullOrBlank()) return false
        val start = AppRows.text(payload, "start_date")?.takeIf { ISO_DATE.matches(it) } ?: return false
        if (AppRows.flag(payload, "is_current") == true) return true
        val end = AppRows.text(payload, "end_date")?.takeIf { ISO_DATE.matches(it) } ?: return false
        return end >= start
    }

    fun displayName(storagePath: String): String {
        val base = storagePath.substringAfterLast('/')
        return if (NAME_SEPARATOR in base) base.substringAfter(NAME_SEPARATOR) else base
    }

    /** "pdf" أو "docx" من امتداد الاسم، وإلا null. */
    fun fileType(fileName: String): String? = when (fileName.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "pdf"
        "docx" -> "docx"
        else -> null
    }

    fun mime(fileType: String): String =
        if (fileType == "docx") {
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        } else {
            "application/pdf"
        }

    /** مسار فريد لكل رفع (السيرفر بيمنع إعادة استخدام أي مسار اتحذف): `<uid>/<8>__<اسم آمن>`. */
    fun storagePath(userId: String, uniqueId: String, fileName: String, fileType: String): String {
        val stem = fileName.substringBeforeLast('.', fileName)
        val safe = stem.map { if (it.isAsciiLetterOrDigit() || it == '-' || it == '.') it else '_' }
            .joinToString("")
            .trim('.', '_')
            .ifEmpty { "cv" }
            .take(MAX_NAME_LENGTH)
        val short = uniqueId.filter { it.isAsciiLetterOrDigit() }.take(8)
        return "$userId/$short$NAME_SEPARATOR$safe.$fileType"
    }

    fun suggestion(row: Map<String, Any?>, local: CvSuggestionDecision?): CvSuggestionDto? {
        val id = AppRows.text(row, "id") ?: return null
        val payload = MiniJson.asObject(row["payload"]) ?: emptyMap()
        val kind = AppRows.text(row, "kind") ?: return null
        val (type, title, detail) = when (kind) {
            "SKILL" -> Triple(
                "skill",
                AppRows.text(payload, "matched_term") ?: AppRows.text(payload, "skill_id"),
                null
            )
            "EXPERIENCE" -> Triple(
                "experience",
                AppRows.text(payload, "job_title") ?: AppRows.text(payload, "raw_text")?.take(MAX_TITLE),
                joinParts(AppRows.text(payload, "company_name"), period(payload))
            )
            "CERTIFICATION" -> credential("certification", payload)
            "COURSE" -> credential("course", payload)
            else -> return null
        }
        if (title == null) return null
        return CvSuggestionDto(
            id = id,
            type = type,
            title = title,
            detail = detail,
            decision = when (local) {
                CvSuggestionDecision.ACCEPTED -> "accepted"
                CvSuggestionDecision.REJECTED -> "rejected"
                else -> "pending"
            }
        )
    }

    private fun credential(type: String, payload: Map<String, Any?>): Triple<String, String?, String?> =
        Triple(
            type,
            AppRows.text(payload, "title") ?: AppRows.text(payload, "raw_text")?.take(MAX_TITLE),
            joinParts(AppRows.text(payload, "issuer"), AppRows.text(payload, "issue_date")?.take(4))
        )

    private fun period(payload: Map<String, Any?>): String? {
        val start = AppRows.text(payload, "start_date")?.take(4) ?: return null
        val end = if (AppRows.flag(payload, "is_current") == true) {
            "الآن"
        } else {
            AppRows.text(payload, "end_date")?.take(4)
        }
        return if (end == null) start else "$start - $end"
    }

    private fun joinParts(vararg parts: String?): String? =
        parts.filterNotNull().filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { null }

    private fun Char.isAsciiLetterOrDigit(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'

    private const val MAX_TITLE = 60
}
''')

# ------------------------------------------------------------------- repository
put(MAIN + "/data/repository/RealCvRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CvMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CvRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.CvContentReader
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionSetDto
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository
import java.util.UUID
import kotlinx.coroutines.withContext

/**
 * السيرة الذاتية على Supabase المحلي.
 *
 * - الرفع: الملف يترفع على Storage (`cv-documents/<uid>/<8>__<اسم>.pdf|docx`، ٥ ميجا، مسار جديد
 *   في كل مرة)، بعدين صف `cv_documents`، وبعدين بيتفعّل (السيرة النشطة واحدة بس: الأقدم بيتعطّل الأول).
 *   لو الصف فشل بعد الرفع بنحاول نمسح الملف.
 * - الاستبدال: رفع جديد + تفعيله + `rpc/delete_cv_document` للقديم (مفيش تعديل في المكان لأن
 *   المسار مش بيتغيّر). المعرّف بيتغيّر والحالة "لم تُحلَّل".
 * - التحليل: `functions/v1/parse-cv` بيرد بعد ما يخلص (مفيش polling). `CV_ALREADY_PARSED` = نجاح.
 * - الاقتراحات: `cv_suggestions` اللي PENDING. قرار قبول/رفض بيتحفظ محليًا (السيرفر ملوش حالة
 *   "معلّق بقرار")، و"تأكيد المراجعة" بيبعت القرارات كلها بـ `rpc/review_cv_suggestions`
 *   (حتى ١٠٠ قرار في النداء). اللي من غير قرار بيفضل PENDING.
 * - [source] جاي من الشاشة (Uri كنص). من غيره (المسار المحاكى) الرد Validation("cv_file_unreadable").
 */
class RealCvRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?,
    private val reader: CvContentReader,
    private val dispatchers: AppDispatchers,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) : CvRepository {

    private val lock = Any()
    private val decisions = HashMap<String, MutableMap<String, CvSuggestionDecision>>()

    override suspend fun loadFiles(): AppResult<List<CvFile>> {
        val rows = gateway.rows(
            "rest/v1/cv_documents",
            mapOf("select" to CvRowMapper.FILE_SELECT, "order" to "uploaded_at.desc")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { row -> CvRowMapper.file(row)?.let { CvMapper.toDomain(it) } })
    }

    override suspend fun uploadCv(fileName: String, sizeKb: Int, source: String?): AppResult<List<CvFile>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val created = addDocument(uid, fileName, source).getOrReturn { return it }
        activate(created).getOrReturn { return it }
        return loadFiles()
    }

    override suspend fun replaceCv(
        cvId: String,
        fileName: String,
        sizeKb: Int,
        source: String?
    ): AppResult<List<CvFile>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (!AppRows.isUuid(cvId)) return notFound()
        val created = addDocument(uid, fileName, source).getOrReturn { return it }
        activate(created).getOrReturn { return it }
        gateway.rpcRow("delete_cv_document", mapOf("p_cv_document_id" to cvId)).getOrReturn { return it }
        forget(cvId)
        return loadFiles()
    }

    override suspend fun deleteCv(cvId: String): AppResult<List<CvFile>> {
        if (!AppRows.isUuid(cvId)) return notFound()
        gateway.rpcRow("delete_cv_document", mapOf("p_cv_document_id" to cvId)).getOrReturn { return it }
        forget(cvId)
        return loadFiles()
    }

    override suspend fun analyzeCv(cvId: String): AppResult<String> {
        if (!AppRows.isUuid(cvId)) return notFound()
        return when (val result = gateway.function("parse-cv", mapOf("cv_document_id" to cvId))) {
            is AppResult.Success -> {
                forget(cvId)
                AppResult.Success(cvId)
            }
            is AppResult.Failure ->
                if (result.error == AppError.Conflict(ALREADY_PARSED_CODE)) AppResult.Success(cvId) else result
        }
    }

    override suspend fun loadSuggestions(cvId: String): AppResult<CvSuggestionSet> {
        if (!AppRows.isUuid(cvId)) return notFound()
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        return AppResult.Success(buildSet(cvId, loaded.first, loaded.second))
    }

    override suspend fun decideSuggestion(
        cvId: String,
        suggestionId: String,
        decision: CvSuggestionDecision
    ): AppResult<CvSuggestionSet> {
        if (!AppRows.isUuid(cvId) || !AppRows.isUuid(suggestionId)) return notFound()
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        // Same rule the server enforces on confirm: stop an incomplete EXPERIENCE here, so the whole
        // review call does not fail later on one item the user cannot fix (no edit form yet).
        if (decision == CvSuggestionDecision.ACCEPTED && !CvRowMapper.canConfirm(target)) {
            return AppResult.Failure(AppError.Validation(EXPERIENCE_REVIEW_CODE))
        }
        synchronized(lock) {
            val map = decisions.getOrPut(cvId) { HashMap() }
            if (decision == CvSuggestionDecision.PENDING) {
                map.remove(suggestionId)
            } else {
                map[suggestionId] = decision
            }
            Unit
        }
        return AppResult.Success(buildSet(cvId, loaded.first, loaded.second))
    }

    /** Signed URL (5 minutes) for the private object, so the screen can open the file. */
    override suspend fun signedFileUrl(cvId: String): AppResult<String> {
        if (!AppRows.isUuid(cvId)) return notFound()
        val document = gateway.rows(
            "rest/v1/cv_documents",
            mapOf("select" to "id,storage_path", "id" to "eq.$cvId", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull() ?: return notFound()
        val path = AppRows.text(document, "storage_path") ?: return notFound()
        return gateway.signedUrl("cv-documents", path)
    }

    /** File name (from storage_path) and the PENDING rows of one CV. */
    private suspend fun fetchSuggestions(cvId: String): AppResult<Pair<String, List<Map<String, Any?>>>> {
        val document = gateway.rows(
            "rest/v1/cv_documents",
            mapOf("select" to "id,storage_path", "id" to "eq.$cvId", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull() ?: return notFound()
        val rows = pendingRows(cvId).getOrReturn { return it }
        return AppResult.Success(CvRowMapper.displayName(AppRows.text(document, "storage_path") ?: "") to rows)
    }

    private fun buildSet(cvId: String, fileName: String, rows: List<Map<String, Any?>>): CvSuggestionSet {
        val local = synchronized(lock) { decisions[cvId]?.toMap().orEmpty() }
        val items = rows.mapNotNull { row -> CvRowMapper.suggestion(row, AppRows.text(row, "id")?.let { local[it] }) }
        return CvMapper.toDomain(CvSuggestionSetDto(cv_id = cvId, file_name = fileName, suggestions = items))
    }

    override suspend fun confirmReview(cvId: String): AppResult<Int> {
        if (!AppRows.isUuid(cvId)) return notFound()
        val rows = pendingRows(cvId).getOrReturn { return it }
        val local = synchronized(lock) { decisions[cvId]?.toMap().orEmpty() }
        val payload = rows.mapNotNull { row ->
            val id = AppRows.text(row, "id") ?: return@mapNotNull null
            when (local[id]) {
                CvSuggestionDecision.ACCEPTED -> mapOf("id" to id, "status" to "CONFIRMED")
                CvSuggestionDecision.REJECTED -> mapOf("id" to id, "status" to "REJECTED")
                else -> null
            }
        }
        if (payload.isEmpty()) return AppResult.Success(0)
        var confirmed = 0L
        for (chunk in payload.chunked(REVIEW_CHUNK)) {
            val reply = gateway.rpcRow("review_cv_suggestions", mapOf("p_decisions" to chunk))
                .getOrReturn { return it }
            confirmed += AppRows.number(reply, "confirmed") ?: 0L
            synchronized(lock) { chunk.forEach { decisions[cvId]?.remove(it.getValue("id")) } }
        }
        return AppResult.Success(confirmed.toInt())
    }

    // ------------------------------------------------------------------ helpers

    private suspend fun pendingRows(cvId: String): AppResult<List<Map<String, Any?>>> = gateway.rows(
        "rest/v1/cv_suggestions",
        mapOf(
            "select" to CvRowMapper.SUGGESTION_SELECT,
            "cv_document_id" to "eq.$cvId",
            "status" to "eq.PENDING",
            "order" to "created_at.asc"
        )
    )

    /** بيرفع الملف وينشئ صف `cv_documents`، ويرجّع معرّف الصف. */
    private suspend fun addDocument(uid: String, fileName: String, source: String?): AppResult<String> {
        val reference = source?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Validation(UNREADABLE_CODE))
        val type = CvRowMapper.fileType(fileName)
            ?: return AppResult.Failure(AppError.Validation(FILE_TYPE_CODE))
        val bytes = withContext(dispatchers.io) { runCatching { reader.read(reference) }.getOrNull() }
        if (bytes == null || bytes.isEmpty()) return AppResult.Failure(AppError.Validation(UNREADABLE_CODE))
        if (bytes.size > CvContentReader.MAX_BYTES) return AppResult.Failure(AppError.Validation(TOO_LARGE_CODE))

        val path = CvRowMapper.storagePath(uid, newId(), fileName, type)
        val objectPath = "storage/v1/object/cv-documents/$path"
        gateway.upload(objectPath, bytes, CvRowMapper.mime(type)).getOrReturn { return it }
        val inserted = gateway.insertReturning(
            "rest/v1/cv_documents",
            linkedMapOf(
                "graduate_id" to uid,
                "storage_path" to path,
                "file_type" to type,
                "size_bytes" to bytes.size
            )
        )
        return when (inserted) {
            is AppResult.Failure -> {
                gateway.remove(objectPath, emptyMap())
                inserted
            }
            is AppResult.Success -> AppResult.Success(
                AppRows.text(inserted.value, "id") ?: return AppResult.Failure(AppError.MalformedResponse)
            )
        }
    }

    /** السيرة النشطة واحدة (فهرس فريد): بنعطّل الحالية الأول وبعدين بنفعّل الجديدة. */
    private suspend fun activate(documentId: String): AppResult<Unit> {
        gateway.update(
            "rest/v1/cv_documents",
            mapOf("is_active" to "eq.true"),
            mapOf("is_active" to false)
        ).getOrReturn { return it }
        gateway.update(
            "rest/v1/cv_documents",
            mapOf("id" to "eq.$documentId"),
            mapOf("is_active" to true)
        ).getOrReturn { return it }
        return AppResult.Success(Unit)
    }

    private fun forget(cvId: String) {
        synchronized(lock) { decisions.remove(cvId) }
    }

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private fun notFound(): AppResult.Failure = AppResult.Failure(AppError.NotFound(NOT_FOUND_CODE))

    companion object {
        const val NOT_FOUND_CODE = "cv_not_found"
        const val UNREADABLE_CODE = "cv_file_unreadable"
        const val FILE_TYPE_CODE = "cv_file_type"
        const val TOO_LARGE_CODE = "cv_too_large"
        const val ALREADY_PARSED_CODE = "CV_ALREADY_PARSED"
        const val EXPERIENCE_REVIEW_CODE = "CV_EXPERIENCE_NEEDS_REVIEW"
        private const val REVIEW_CHUNK = 100
    }
}
''')

# ------------------------------------------------- interface, VM, screen, fake, container
patch(MAIN + "/domain/repository/CvRepository.kt", "source: String? = null", [
    ("    suspend fun uploadCv(fileName: String, sizeKb: Int): AppResult<List<CvFile>>",
     "    suspend fun uploadCv(fileName: String, sizeKb: Int, source: String? = null): AppResult<List<CvFile>>"),
    ("    suspend fun replaceCv(cvId: String, fileName: String, sizeKb: Int): AppResult<List<CvFile>>",
     "    suspend fun replaceCv(\n        cvId: String,\n        fileName: String,\n        sizeKb: Int,\n        source: String? = null\n    ): AppResult<List<CvFile>>"),
])
patch(MAIN + "/data/repository/FakeCvRepository.kt", "source: String?", [
    ("    override suspend fun uploadCv(fileName: String, sizeKb: Int): AppResult<List<CvFile>> =",
     "    override suspend fun uploadCv(fileName: String, sizeKb: Int, source: String?): AppResult<List<CvFile>> ="),
    ("        sizeKb: Int\n    ): AppResult<List<CvFile>> = apiCall(dispatchers) {\n        delay(latencyMillis)\n        failIfNeeded()\n\n        val target",
     "        sizeKb: Int,\n        source: String?\n    ): AppResult<List<CvFile>> = apiCall(dispatchers) {\n        delay(latencyMillis)\n        failIfNeeded()\n\n        val target"),
])
patch(MAIN + "/feature/cv/presentation/CvFilesViewModel.kt", "source: String? = null", [
    ("    fun onFilePicked(fileName: String, sizeKb: Int) {", "    fun onFilePicked(fileName: String, sizeKb: Int, source: String? = null) {"),
    ("cvRepository.uploadCv(fileName, sizeKb)", "cvRepository.uploadCv(fileName, sizeKb, source)"),
    ("    fun onPickedFile(fileName: String, sizeKb: Int) {", "    fun onPickedFile(fileName: String, sizeKb: Int, source: String? = null) {"),
    ("            replaceFile(fileName, sizeKb)\n", "            replaceFile(fileName, sizeKb, source)\n"),
    ("            onFilePicked(fileName, sizeKb)\n", "            onFilePicked(fileName, sizeKb, source)\n"),
    ("    private fun replaceFile(fileName: String, sizeKb: Int) {", "    private fun replaceFile(fileName: String, sizeKb: Int, source: String?) {"),
    ("cvRepository.replaceCv(cvId, fileName, sizeKb)", "cvRepository.replaceCv(cvId, fileName, sizeKb, source)"),
])
patch(MAIN + "/feature/cv/presentation/CvFilesScreen.kt", "meta.first, meta.second, uri.toString()", [
    ('registry?.register("cv-pick", ActivityResultContracts.OpenDocument()) { uri: Uri? ->\n            if (uri != null) {\n                val meta = readFileMeta(context, uri)\n                viewModel.onPickedFile(meta.first, meta.second)',
     'registry?.register("cv-pick", ActivityResultContracts.OpenDocument()) { uri: Uri? ->\n            if (uri != null) {\n                val meta = readFileMeta(context, uri)\n                viewModel.onPickedFile(meta.first, meta.second, uri.toString())'),
    ('registry?.register("cv-replace", ActivityResultContracts.OpenDocument()) { uri: Uri? ->\n            if (uri != null) {\n                val meta = readFileMeta(context, uri)\n                viewModel.onPickedFile(meta.first, meta.second)',
     'registry?.register("cv-replace", ActivityResultContracts.OpenDocument()) { uri: Uri? ->\n            if (uri != null) {\n                val meta = readFileMeta(context, uri)\n                viewModel.onPickedFile(meta.first, meta.second, uri.toString())'),
])

CONTAINER = MAIN + "/core/di/AppContainer.kt"
patch(CONTAINER, "RealCvRepository(", [
    ("import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository\n",
     "import com.example.alumni_connect_ai_redesign.core.platform.ContentResolverCvReader\n"
     "import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository\n"
     "import com.example.alumni_connect_ai_redesign.data.repository.RealCvRepository\n"),
    ("        FakeCvRepository(dispatchers = dispatchers)\n",
     "        if (supabase == null) {\n"
     "            FakeCvRepository(dispatchers = dispatchers)\n"
     "        } else {\n"
     "            RealCvRepository(\n"
     "                gateway = backend,\n"
     "                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } },\n"
     "                reader = ContentResolverCvReader(appContext),\n"
     "                dispatchers = dispatchers\n"
     "            )\n"
     "        }\n"),
    ("ApiClient(requireNotNull(supabase), UrlConnectionTransport())",
     "ApiClient(requireNotNull(supabase), UrlConnectionTransport(timeoutMillis = 60_000))"),
])

# ------------------------------------------------------------------------ tests
put(TEST + "/repository/RealCvRepositoryTest.kt", r'''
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
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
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
        TerminalReport.expectEquals(feature, "{\"is_active\":false}", transport.requests[2].body)
        TerminalReport.expectTrue(feature, transport.requests[3].url.contains("id=eq.$cv1"), "activate the new one")
        TerminalReport.expectEquals(feature, "{\"is_active\":true}", transport.requests[3].body)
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
        TerminalReport.expectEquals(feature, "{\"expiresIn\":300}", transport.requests[1].body)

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
}
''')

# ============================================================ round 33b: states, errors, open file
RES = "app/src/main/res"
PRES = MAIN + "/feature/cv/presentation"

patch(MAIN + "/domain/model/CvFile.kt", "enum class CvParseState", [(
    "data class CvFile(\n    val id: String,\n    val fileName: String,\n    val sizeKb: Int,\n    val uploadedAt: AppInstant,\n    val status: CvFileStatus\n)",
    "/** parse_status from the server (cv_documents.parse_status). */\nenum class CvParseState { PENDING, PROCESSING, DONE, FAILED }\n\n"
    "data class CvFile(\n    val id: String,\n    val fileName: String,\n    val sizeKb: Int,\n    val uploadedAt: AppInstant,\n    val status: CvFileStatus,\n"
    "    val parseState: CvParseState = CvParseState.PENDING,\n    /** error_message of a FAILED parse (a server code such as CV_NO_TEXT_FOUND). */\n    val errorCode: String? = null\n)")])

patch(MAIN + "/data/remote/dto/CvDtos.kt", "val parse_state", [(
    "    val uploaded_at: String,\n    val status: String\n)",
    "    val uploaded_at: String,\n    val status: String,\n    val parse_state: String? = null,\n    val error_code: String? = null\n)")])

patch(MAIN + "/data/mapper/CvMapper.kt", "CvParseState", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus\nimport com.example.alumni_connect_ai_redesign.domain.model.CvParseState\n"),
    ('            "unparsed" -> CvFileStatus.UNPARSED\n            else -> throw TransportFailure(TransportError.Parse)\n        }\n    )',
     '            "unparsed" -> CvFileStatus.UNPARSED\n            else -> throw TransportFailure(TransportError.Parse)\n        },\n'
     '        parseState = when (dto.parse_state) {\n            "PENDING" -> CvParseState.PENDING\n            "PROCESSING" -> CvParseState.PROCESSING\n'
     '            "DONE" -> CvParseState.DONE\n            "FAILED" -> CvParseState.FAILED\n'
     '            else -> if (dto.status == "active") CvParseState.DONE else CvParseState.PENDING\n        },\n        errorCode = dto.error_code\n    )')])

# repository: signed URL (default keeps every other implementation compiling)
patch(MAIN + "/domain/repository/CvRepository.kt", "signedFileUrl", [
    ("import com.example.alumni_connect_ai_redesign.core.common.AppResult\n",
     "import com.example.alumni_connect_ai_redesign.core.common.AppResult\nimport com.example.alumni_connect_ai_redesign.core.common.error.AppError\n"),
    ("    suspend fun confirmReview(cvId: String): AppResult<Int>\n}",
     "    suspend fun confirmReview(cvId: String): AppResult<Int>\n\n"
     "    /**\n     * رابط مؤقت (٥ دقايق) لفتح الملف من التخزين الخاص. الافتراضي \"مش متاح\" (المسار المحاكى\n"
     "     * مفيهوش ملف حقيقي).\n     */\n"
     "    suspend fun signedFileUrl(cvId: String): AppResult<String> =\n"
     "        AppResult.Failure(AppError.NotFound(\"cv_file_unavailable\"))\n}")])

patch(MAIN + "/core/network/ApiClient.kt", "fun urlFor", [(
    "    private fun queryString(query: Map<String, String>): String {",
    "    /** Absolute URL for a backend path (used to build the signed Storage link). */\n"
    "    fun urlFor(path: String): String = config.urlFor(path)\n\n"
    "    private fun queryString(query: Map<String, String>): String {")])

patch(MAIN + "/data/remote/BackendGateway.kt", "suspend fun signedUrl", [(
    "    /** DELETE بفلتر. */",
    "    /**\n     * رابط موقّع لملف في bucket خاص: `POST storage/v1/object/sign/<bucket>/<path>` بـ `{expiresIn}`،\n"
    "     * والرد `{signedURL: \"/object/sign/...?token=...\"}` (اتجاه Supabase Storage، مش موثّق في docs المشروع).\n     */\n"
    "    suspend fun signedUrl(bucket: String, path: String, expiresInSeconds: Int = 300): AppResult<String> {\n"
    "        val value = when (\n"
    "            val raw = apiCall(dispatchers) {\n"
    "                api.post(\"storage/v1/object/sign/$bucket/$path\", mapOf(\"expiresIn\" to expiresInSeconds), ApiAuth.Session)\n"
    "            }\n"
    "        ) {\n"
    "            is AppResult.Failure -> return AppResult.Failure(raw.error)\n"
    "            is AppResult.Success -> raw.value\n"
    "        }\n"
    "        val reply = MiniJson.asObject(value)\n"
    "        val signed = (AppRows.text(reply, \"signedURL\") ?: AppRows.text(reply, \"signedUrl\"))\n"
    "            ?.takeIf { it.isNotBlank() } ?: return AppResult.Failure(AppError.MalformedResponse)\n"
    "        if (signed.startsWith(\"http://\") || signed.startsWith(\"https://\")) return AppResult.Success(signed)\n"
    "        val relative = if (signed.startsWith(\"/storage/v1/\")) signed else \"/storage/v1\" + (if (signed.startsWith(\"/\")) signed else \"/\" + signed)\n"
    "        return AppResult.Success(api.urlFor(relative))\n"
    "    }\n\n"
    "    /** DELETE بفلتر. */")])

# texts
patch(PRES + "/CvTexts.kt", "cvMessageRes", [
    ("import com.example.alumni_connect_ai_redesign.R\n",
     "import com.example.alumni_connect_ai_redesign.R\nimport com.example.alumni_connect_ai_redesign.core.common.error.AppError\nimport com.example.alumni_connect_ai_redesign.core.common.error.messageRes\n"),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvFile\nimport com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus\nimport com.example.alumni_connect_ai_redesign.domain.model.CvParseState\n"),
    ("/** اسم تبويب نوع الاقتراح. */",
     '''/** Pill of one file row: the server parse state wins while processing or failed. */
@StringRes
fun CvFile.pillLabelRes(): Int = when (parseState) {
    CvParseState.PROCESSING -> R.string.cv_status_processing
    CvParseState.FAILED -> R.string.cv_status_failed
    else -> status.labelRes()
}

fun CvFile.pillTone(): AppPillTone = when (parseState) {
    CvParseState.PROCESSING -> AppPillTone.INFO
    CvParseState.FAILED -> AppPillTone.BAD
    else -> status.tone()
}

/** Message for a server or local CV code (parse-cv, review_cv_suggestions, upload checks), or null. */
@StringRes
fun cvCodeRes(code: String?): Int? = when (code) {
    "CV_NO_TEXT_FOUND" -> R.string.cv_err_no_text
    "CV_TOO_MANY_PAGES" -> R.string.cv_err_too_many_pages
    "CV_INVALID_FILE" -> R.string.cv_err_invalid_file
    "CV_FILE_TYPE_MISMATCH" -> R.string.cv_err_type_mismatch
    "CV_SIZE_MISMATCH" -> R.string.cv_err_invalid_file
    "CV_DOCUMENT_TOO_LARGE", "cv_too_large" -> R.string.cv_err_too_large
    "CV_DOWNLOAD_FAILED" -> R.string.cv_err_download
    "CV_ALREADY_PROCESSING" -> R.string.cv_err_processing
    "CV_EXPERIENCE_NEEDS_REVIEW" -> R.string.cv_err_experience_review
    "CURRENT_JOB_CONFLICT" -> R.string.cv_err_current_job
    "INVALID_CV_DATE_RANGE" -> R.string.cv_err_date_range
    "CV_CREDENTIAL_NEEDS_REVIEW" -> R.string.cv_err_credential_review
    "CV_PROCESSING_FAILED", "CV_FINALIZATION_FAILED" -> R.string.cv_err_parse_failed
    "cv_file_unreadable" -> R.string.cv_err_unreadable
    "cv_file_type" -> R.string.cv_err_file_type
    "cv_file_unavailable" -> R.string.cv_err_unavailable
    else -> null
}

/** Like [messageRes] but with the CV-specific wording when the backend sent a CV code. */
@StringRes
fun AppError.cvMessageRes(): Int = when (this) {
    is AppError.Validation -> cvCodeRes(code) ?: messageRes()
    is AppError.Conflict -> cvCodeRes(code) ?: messageRes()
    is AppError.NotFound -> cvCodeRes(code) ?: messageRes()
    else -> messageRes()
}

/** اسم تبويب نوع الاقتراح. */''')])

# view model
VM = PRES + "/CvFilesViewModel.kt"
patch(VM, "onOpenFileRequested", [
    ("import kotlinx.coroutines.channels.Channel\n",
     "import kotlinx.coroutines.Job\nimport kotlinx.coroutines.channels.Channel\nimport kotlinx.coroutines.delay\n"),
    ("    data class Analyzed(val cvId: String) : CvFilesEvent\n}",
     "    data class Analyzed(val cvId: String) : CvFilesEvent\n\n    /** Signed link of the CV: the screen opens it with ACTION_VIEW. */\n    data class OpenUrl(val url: String) : CvFilesEvent\n}"),
    ("    val isDeleting: Boolean = false\n) {",
     "    val isDeleting: Boolean = false,\n    val isOpening: Boolean = false\n) {"),
    ("                is AppResult.Success -> mutableState.update {\n                    it.copy(isLoading = false, files = result.value, error = null)\n                }\n",
     "                is AppResult.Success -> {\n                    mutableState.update {\n                        it.copy(isLoading = false, files = result.value, error = null)\n                    }\n                    pollWhileProcessing()\n                }\n"),
    ("                is AppResult.Failure -> mutableState.update {\n                    it.copy(isAnalyzing = false, actionError = result.error)\n                }\n",
     "                is AppResult.Failure -> {\n                    mutableState.update { it.copy(isAnalyzing = false, actionError = result.error) }\n"
     "                    // Another parse-cv call holds the file: refresh and follow its state.\n"
     "                    if (result.error == AppError.Conflict(\"CV_ALREADY_PROCESSING\")) load()\n                }\n"),
    ('    private companion object {\n        /** مفتاح نوع الطلب في [SavedStateHandle]. */\n        const val KEY_MODE = "cvPickerMode"\n    }',
     '''    /** Tap on a file: ask for a signed link, then the screen opens it. */
    fun onOpenFileRequested(cvId: String) {
        if (mutableState.value.isOpening) return
        mutableState.update { it.copy(isOpening = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.signedFileUrl(cvId)) {
                is AppResult.Success -> {
                    mutableState.update { it.copy(isOpening = false) }
                    eventChannel.send(CvFilesEvent.OpenUrl(result.value))
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isOpening = false, actionError = result.error)
                }
            }
        }
    }

    private var pollJob: Job? = null

    /**
     * While a file is PROCESSING (a parse-cv call from elsewhere, or one that outlived the app's
     * wait) the list is re-read every few seconds, at most [MAX_POLLS] times.
     */
    private fun pollWhileProcessing() {
        pollJob?.cancel()
        if (mutableState.value.files.none { it.parseState == CvParseState.PROCESSING }) return
        pollJob = viewModelScope.launch {
            var attempts = 0
            while (attempts < MAX_POLLS && mutableState.value.files.any { it.parseState == CvParseState.PROCESSING }) {
                delay(POLL_MILLIS)
                attempts++
                when (val result = cvRepository.loadFiles()) {
                    is AppResult.Success -> mutableState.update { it.copy(files = result.value) }
                    is AppResult.Failure -> return@launch
                }
            }
        }
    }

    private companion object {
        /** مفتاح نوع الطلب في [SavedStateHandle]. */
        const val KEY_MODE = "cvPickerMode"
        const val POLL_MILLIS = 3_000L
        const val MAX_POLLS = 20
    }'''),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus\nimport com.example.alumni_connect_ai_redesign.domain.model.CvParseState\n")])

# screens
SCR = PRES + "/CvFilesScreen.kt"
patch(SCR, "CvFilesEvent.OpenUrl", [
    ("                is CvFilesEvent.Analyzed -> onOpenSuggestions(event.cvId)\n",
     "                is CvFilesEvent.Analyzed -> onOpenSuggestions(event.cvId)\n\n"
     "                is CvFilesEvent.OpenUrl -> {\n"
     "                    val view = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(event.url))\n"
     "                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)\n"
     "                    try {\n"
     "                        context.startActivity(view)\n"
     "                    } catch (missing: android.content.ActivityNotFoundException) {\n"
     "                        Toast.makeText(context, plainString(context, R.string.cv_open_no_app), Toast.LENGTH_SHORT).show()\n"
     "                    }\n"
     "                }\n"),
    ("        onOpenFile = onOpenSuggestions,\n", "        onOpenFile = viewModel::onOpenFileRequested,\n"),
    ("                text = appString(actionError.messageRes()),", "                text = appString(actionError.cvMessageRes()),"),
    ("                text = appString(file.status.labelRes()),\n                tone = file.status.tone()",
     "                text = appString(file.pillLabelRes()),\n                tone = file.pillTone()"),
    ("                    color = palette.inkTertiary\n                )\n            }\n\n            Spacer(modifier = Modifier.width(11.dp))\n\n            AppStatusPill(",
     "                    color = palette.inkTertiary\n                )\n"
     "                if (file.parseState == CvParseState.FAILED) {\n"
     "                    Text(\n"
     "                        text = appString(cvCodeRes(file.errorCode) ?: R.string.cv_failed_generic),\n"
     "                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.5.sp),\n"
     "                        color = AppTokens.Clay\n"
     "                    )\n"
     "                }\n"
     "            }\n\n            Spacer(modifier = Modifier.width(11.dp))\n\n            AppStatusPill("),
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvFile\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvFile\nimport com.example.alumni_connect_ai_redesign.domain.model.CvParseState\n")])

patch(PRES + "/CvSuggestionsScreen.kt", "cvMessageRes", [
    ("                    text = appString(actionError.messageRes()),", "                    text = appString(actionError.cvMessageRes()),")])

S_EN = '''
    <string name="cv_status_processing">Analyzing</string>
    <string name="cv_status_failed">Analysis failed</string>
    <string name="cv_failed_generic">The analysis failed. Tap Analyze CV to try again.</string>
    <string name="cv_err_no_text">No readable text in this file. Upload a PDF or DOCX with real text, not a scan.</string>
    <string name="cv_err_too_many_pages">The PDF has more than 40 pages. Upload a shorter CV.</string>
    <string name="cv_err_invalid_file">The file could not be read. Check that it is a valid PDF or DOCX.</string>
    <string name="cv_err_type_mismatch">The file type does not match its content.</string>
    <string name="cv_err_too_large">The file is larger than 5 MB.</string>
    <string name="cv_err_download">The server could not read the stored file. Try again.</string>
    <string name="cv_err_processing">This CV is already being analyzed. The status will update here.</string>
    <string name="cv_err_experience_review">This experience is missing a company, a title or a start date, so it cannot be confirmed. Reject it or add it manually.</string>
    <string name="cv_err_current_job">You already have a current job. Reject this one or end the other first.</string>
    <string name="cv_err_date_range">The end date is before the start date.</string>
    <string name="cv_err_credential_review">This item has no title, so it cannot be confirmed.</string>
    <string name="cv_err_parse_failed">The analysis failed on the server. Try again in a moment.</string>
    <string name="cv_err_unreadable">The selected file could not be read. Pick it again.</string>
    <string name="cv_err_file_type">Only PDF and DOCX files are accepted.</string>
    <string name="cv_err_unavailable">The file is not available to open right now.</string>
    <string name="cv_open_no_app">No app found to open this file.</string>
'''
S_AR = '''
    <string name="cv_status_processing">قيد التحليل</string>
    <string name="cv_status_failed">فشل التحليل</string>
    <string name="cv_failed_generic">فشل التحليل. اضغط "تحليل السيرة" للمحاولة تاني.</string>
    <string name="cv_err_no_text">مفيش نص مقروء في الملف. ارفع PDF أو DOCX فيه نص حقيقي مش صورة ممسوحة.</string>
    <string name="cv_err_too_many_pages">ملف الـ PDF أكتر من ٤٠ صفحة. ارفع سيرة أقصر.</string>
    <string name="cv_err_invalid_file">الملف مش قابل للقراءة. اتأكد إنه PDF أو DOCX سليم.</string>
    <string name="cv_err_type_mismatch">نوع الملف مش مطابق لمحتواه.</string>
    <string name="cv_err_too_large">حجم الملف أكبر من ٥ ميجا.</string>
    <string name="cv_err_download">السيرفر مقدرش يقرأ الملف المخزّن. جرّب تاني.</string>
    <string name="cv_err_processing">السيرة بتتحلّل بالفعل. الحالة هتتحدّث هنا.</string>
    <string name="cv_err_experience_review">الخبرة دي ناقصها شركة أو مسمى أو تاريخ بداية، فمينفعش تتأكد. ارفضها أو ضيفها يدوي.</string>
    <string name="cv_err_current_job">عندك وظيفة حالية بالفعل. ارفض دي أو أنهي التانية الأول.</string>
    <string name="cv_err_date_range">تاريخ النهاية قبل تاريخ البداية.</string>
    <string name="cv_err_credential_review">العنصر ده من غير عنوان، فمينفعش يتأكد.</string>
    <string name="cv_err_parse_failed">التحليل فشل عند السيرفر. جرّب تاني بعد شوية.</string>
    <string name="cv_err_unreadable">الملف اللي اخترته مش قابل للقراءة. اختاره تاني.</string>
    <string name="cv_err_file_type">بنقبل ملفات PDF و DOCX بس.</string>
    <string name="cv_err_unavailable">الملف مش متاح للفتح دلوقتي.</string>
    <string name="cv_open_no_app">مفيش تطبيق يفتح الملف ده.</string>
'''
patch(RES + "/values/strings.xml", 'name="cv_err_no_text"', [("</resources>", S_EN.lstrip("\n") + "</resources>")])
patch(RES + "/values-ar/strings.xml", 'name="cv_err_no_text"', [("</resources>", S_AR.lstrip("\n") + "</resources>")])

# ------------------------------------------------------------------------ README
README = "README.txt"
BODY = r'''
== Round 33: CV files, analysis and suggestions from local Supabase ==
Real only when SUPABASE_URL and SUPABASE_ANON_KEY are set (see round 29). Otherwise fakes.
No new dependency. No manifest change (the picker is the existing OpenDocument one).
Small exception to "interfaces and screens untouched": CvRepository.uploadCv/replaceCv got an
optional `source: String? = null` (the picked file's Uri as text); CvFilesViewModel passes it
through; CvFilesScreen passes uri.toString() from its two pickers. Without it the repository
cannot read the bytes (it only had name and size). Domain and data stay free of Android: the Uri
is read by ContentResolverCvReader (core/platform) behind the CvContentReader interface.
Transport: HttpRequest has an optional bodyBytes; ApiClient.upload; BackendGateway.upload and
insertReturning. UrlConnectionTransport timeout is now 60 s (parse-cv answers when it finishes).

Per-screen contract:
- Files (21): cv_documents newest first. Status "unparsed" until parse_status = DONE, then "active".
  Name = part after `__` in storage_path.
- Upload: Storage `cv-documents/<uid>/<8 chars>__<ascii-safe name>.pdf|docx` (max 5 MB, fresh path
  every time, non-ASCII characters in the name become `_`), then the cv_documents row, then it
  becomes the active CV (the old active one is deactivated first: one active CV per user).
  A failed row insert removes the uploaded object. Errors: cv_file_unreadable, cv_file_type,
  cv_too_large (all Validation codes).
- Replace: upload + activate the new file, then rpc/delete_cv_document for the old one. The id changes.
- Delete: rpc/delete_cv_document only (a direct DELETE is revoked). Storage bytes are removed by the
  server-side cleanup worker.
- Analyze (22 entry): functions/v1/parse-cv, synchronous (no polling). CV_ALREADY_PARSED counts as done.
  Failures keep the server code (CV_NO_TEXT_FOUND, CV_TOO_MANY_PAGES, RATE_LIMIT_EXCEEDED...).
- Suggestions (22): cv_suggestions with status PENDING, 4 kinds (SKILL, EXPERIENCE, CERTIFICATION, COURSE).
- Accept/reject: kept in memory only (the server has no "undecided" write). "Confirm review" sends them
  with rpc/review_cv_suggestions (max 100 per call); undecided items stay PENDING. A confirmed
  EXPERIENCE without company, title and start date returns CV_EXPERIENCE_NEEDS_REVIEW.
  Confirmed items are written to the profile by the server (skills, career, certifications, courses).
- Round 33b: file rows show the server parse state (PENDING/PROCESSING/DONE/FAILED): pill "Analyzing"
  / "Analysis failed" plus the error_message as a translated line. A PROCESSING file is polled every 3 s
  (max 20). Tapping a file now opens it (signed URL, 5 min, POST storage/v1/object/sign) with ACTION_VIEW;
  suggestions open from the "Analyze CV" button. Accepting an incomplete EXPERIENCE is blocked with a
  message (CV_EXPERIENCE_NEEDS_REVIEW), because there is no edit form yet. CV error codes have their
  own translated messages (cvMessageRes).
- Still fake: settings, avatar upload, account deletion, attendance, community, company, faculty, admin.
'''
if not os.path.exists(README):
    print("README   README.txt not found: section skipped")
else:
    text = open(README, encoding="utf-8").read()
    if "Round 33: CV files" in text:
        print("already  README.txt")
    else:
        open(README, "w", encoding="utf-8").write(text.rstrip("\n") + "\n" + BODY)
        changed.append(README)
        print("patched  README.txt")

print("")
print("Done. %d file(s) written or patched. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
print("Then reinstall and sign in with graduate.demo@alumni.test.")
