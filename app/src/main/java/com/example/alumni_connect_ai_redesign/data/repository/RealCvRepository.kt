package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.CvMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CvRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.CvContentReader
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionSetDto
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator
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
    private val edits = HashMap<String, MutableMap<String, CvSuggestionFields>>()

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
        // Same rule the server enforces on confirm, on the payload merged with the pending edit.
        // The screen opens the editor for a needs-review item, so this fires only on stale state.
        if (decision == CvSuggestionDecision.ACCEPTED) {
            val edit = synchronized(lock) { edits[cvId]?.get(suggestionId) }
            if (!CvRowMapper.canConfirm(target, edit)) {
                return AppResult.Failure(AppError.Validation(CvRowMapper.reviewCode(AppRows.text(target, "kind"))))
            }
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

    /**
     * تعديل حقول اقتراح (جولة ٣٤: مستوى المهارة، وبيانات الخبرة والشهادات). بيتطبّع
     * ويتتحقق بنفس قواعد السيرفر، ويتخزن محليًا زي القرارات ويتبعت مدموجًا في الـ payload
     * مع "تأكيد المراجعة".
     */
    override suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> {
        if (!AppRows.isUuid(cvId) || !AppRows.isUuid(suggestionId)) return notFound()
        val normalized = CvSuggestionValidator.normalize(fields)
        // تعديل من غير أي قيمة مالوش معنى لأي نوع — بنرفضه قبل أي نداء شبكة.
        if (CvSuggestionValidator.hasNoValues(normalized)) {
            return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        }
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        val type = when (AppRows.text(target, "kind")) {
            "SKILL" -> CvSuggestionType.SKILL
            "EXPERIENCE" -> CvSuggestionType.EXPERIENCE
            "CERTIFICATION" -> CvSuggestionType.CERTIFICATION
            "COURSE" -> CvSuggestionType.COURSE
            else -> return notFound()
        }
        if (CvSuggestionValidator.validate(type, normalized).isNotEmpty() ||
            (type == CvSuggestionType.SKILL && normalized.level == null)
        ) {
            return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        }
        synchronized(lock) { edits.getOrPut(cvId) { HashMap() }[suggestionId] = normalized }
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
        val localEdits = synchronized(lock) { edits[cvId]?.toMap().orEmpty() }
        val items = rows.mapNotNull { row ->
            val rowId = AppRows.text(row, "id")
            CvRowMapper.suggestion(row, rowId?.let { local[it] }, rowId?.let { localEdits[it] })
        }
        return CvMapper.toDomain(CvSuggestionSetDto(cv_id = cvId, file_name = fileName, suggestions = items))
    }

    override suspend fun confirmReview(cvId: String): AppResult<Int> {
        if (!AppRows.isUuid(cvId)) return notFound()
        val rows = pendingRows(cvId).getOrReturn { return it }
        val local = synchronized(lock) { decisions[cvId]?.toMap().orEmpty() }
        val localEdits = synchronized(lock) { edits[cvId]?.toMap().orEmpty() }
        val payload = rows.mapNotNull { row ->
            val id = AppRows.text(row, "id") ?: return@mapNotNull null
            when (local[id]) {
                CvSuggestionDecision.ACCEPTED -> {
                    val entry = linkedMapOf<String, Any?>("id" to id, "status" to "CONFIRMED")
                    val edit = localEdits[id]
                    if (edit != null) {
                        // السيرفر بيستبدل الـ payload المخزن بالمبعوث — بنبعت الأصلي مدموجًا بالتعديل.
                        entry["payload"] = CvRowMapper.mergedPayload(
                            AppRows.text(row, "kind"),
                            MiniJson.asObject(row["payload"]) ?: emptyMap(),
                            edit
                        )
                    }
                    entry
                }
                CvSuggestionDecision.REJECTED -> linkedMapOf<String, Any?>("id" to id, "status" to "REJECTED")
                else -> null
            }
        }
        if (payload.isEmpty()) return AppResult.Success(0)
        var confirmed = 0L
        for (chunk in payload.chunked(REVIEW_CHUNK)) {
            val reply = gateway.rpcRow("review_cv_suggestions", mapOf("p_decisions" to chunk))
                .getOrReturn { return it }
            confirmed += AppRows.number(reply, "confirmed") ?: 0L
            synchronized(lock) {
                chunk.forEach {
                    val rowId = it.getValue("id") as String
                    decisions[cvId]?.remove(rowId)
                    edits[cvId]?.remove(rowId)
                }
            }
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
        synchronized(lock) {
            decisions.remove(cvId)
            edits.remove(cvId)
        }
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
        const val FIELDS_INVALID_CODE = "cv_fields_invalid"
        private const val REVIEW_CHUNK = 100
    }
}
