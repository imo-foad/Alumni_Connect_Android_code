package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvFileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionDto
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields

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
     * Server rule for confirming a suggestion (rpc/review_cv_suggestions), on the payload merged
     * with the user's pending edit: an EXPERIENCE needs company, title and start date (plus end
     * date unless it is the current job, and end not before start); a CERTIFICATION/COURSE needs
     * a title; skills always pass.
     */
    fun canConfirm(row: Map<String, Any?>, edit: CvSuggestionFields? = null): Boolean {
        val kind = AppRows.text(row, "kind")
        val payload = mergedPayload(kind, MiniJson.asObject(row["payload"]) ?: emptyMap(), edit)
        when (kind) {
            "EXPERIENCE" -> {
                if (AppRows.text(payload, "company_name").isNullOrBlank()) return false
                if (AppRows.text(payload, "job_title").isNullOrBlank()) return false
                val start = AppRows.text(payload, "start_date")?.takeIf { ISO_DATE.matches(it) } ?: return false
                if (AppRows.flag(payload, "is_current") == true) return true
                val end = AppRows.text(payload, "end_date")?.takeIf { ISO_DATE.matches(it) } ?: return false
                return end >= start
            }
            "CERTIFICATION", "COURSE" -> return !AppRows.text(payload, "title").isNullOrBlank()
            else -> return true
        }
    }

    /** The server error code shown when [canConfirm] fails for a kind. */
    fun reviewCode(kind: String?): String =
        if (kind == "EXPERIENCE") "CV_EXPERIENCE_NEEDS_REVIEW" else "CV_CREDENTIAL_NEEDS_REVIEW"

    /**
     * دمج تعديل المستخدم فوق الـ payload الأصلي (جولة ٣٤أ: مستوى المهارة ١/٣/٥).
     * السيرفر بيستبدل الـ payload كله لما يتبعت مع القرار، فلازم يتبعت الأصلي مدموجًا.
     */
    fun mergedPayload(
        kind: String?,
        payload: Map<String, Any?>,
        edit: CvSuggestionFields?
    ): Map<String, Any?> {
        if (edit == null) return payload
        val out = LinkedHashMap(payload)
        when (kind) {
            "SKILL" -> {
                val level = edit.level
                if (level == null) out.remove("level") else out["level"] = ProfileRowMapper.levelToRow(level)
            }
            "EXPERIENCE" -> {
                putOrRemove(out, "company_name", edit.company)
                putOrRemove(out, "job_title", edit.title)
                putOrRemove(out, "start_date", edit.startDate)
                out["is_current"] = edit.isCurrent
                // الوظيفة الحالية ملهاش نهاية — القيمة الفاضية بتتمسح.
                if (edit.isCurrent) out.remove("end_date") else putOrRemove(out, "end_date", edit.endDate)
            }
            "CERTIFICATION", "COURSE" -> {
                putOrRemove(out, "title", edit.title)
                putOrRemove(out, "issuer", edit.issuer)
                putOrRemove(out, "issue_date", edit.issueDate)
            }
        }
        return out
    }

    private fun putOrRemove(out: MutableMap<String, Any?>, key: String, value: String?) {
        if (value.isNullOrBlank()) out.remove(key) else out[key] = value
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

    fun suggestion(
        row: Map<String, Any?>,
        local: CvSuggestionDecision?,
        edit: CvSuggestionFields? = null
    ): CvSuggestionDto? {
        val id = AppRows.text(row, "id") ?: return null
        val kind = AppRows.text(row, "kind") ?: return null
        val payload = mergedPayload(kind, MiniJson.asObject(row["payload"]) ?: emptyMap(), edit)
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
            level = if (type == "skill") AppRows.number(payload, "level")?.toInt() else null,
            field_title = when (type) {
                "experience" -> AppRows.text(payload, "job_title")
                "certification", "course" -> AppRows.text(payload, "title")
                else -> null
            },
            company = if (type == "experience") AppRows.text(payload, "company_name") else null,
            start_date = if (type == "experience") AppRows.text(payload, "start_date") else null,
            end_date = if (type == "experience") AppRows.text(payload, "end_date") else null,
            is_current = if (type == "experience") AppRows.flag(payload, "is_current") else null,
            issuer = if (type == "certification" || type == "course") AppRows.text(payload, "issuer") else null,
            issue_date = if (type == "certification" || type == "course") AppRows.text(payload, "issue_date") else null,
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
