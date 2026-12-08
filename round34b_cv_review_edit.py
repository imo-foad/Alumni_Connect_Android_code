#!/usr/bin/env python3
"""
Round 34b: edit sheet for experience and credentials before confirming. Run from the
project root, after 34a:
    python3 round34b_cv_review_edit.py
- Accepting an EXPERIENCE that is missing company/title/start (or end, unless current)
  now opens the edit sheet instead of failing; same for a CERTIFICATION/COURSE with no title.
- The sheet edits company, job title, start/end dates and "current job" for experience,
  and title, issuer, issue date for credentials, with validation (required fields, real
  calendar dates, end not before start). No java.time (minSdk 24).
- Edits are stored locally and sent merged into the decision payload on "Confirm review".
Idempotent. Static edit only: NOT compiled, NOT tested. No new dependency.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"
if not os.path.exists(MAIN + "/core/platform/ActivityOwner.kt"):
    sys.exit("run this from the project root (the folder that contains app/)")
changed = []


def patch(path, marker, pairs):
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


def put(path, marker, content):
    """Write the whole file when the marker of the NEW content is missing."""
    if os.path.exists(path) and marker in open(path, encoding="utf-8").read():
        print("already  " + path)
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8").write(content)
    changed.append(path)
    print("wrote    " + path)


# ---------------------------------------------------------------- domain model
patch(MAIN + "/domain/model/CvFile.kt", "needsReview", [
    ("""/**
 * الحقول اللي المستخدم يقدر يعدّلها قبل تأكيد المراجعة (جولة ٣٤).
 * الجولة دي (٣٤أ): مستوى المهارة بس. الخبرة والشهادات في ٣٤ب.
 */
data class CvSuggestionFields(
    val level: SkillLevel? = null
)""",
     """/**
 * الحقول اللي المستخدم يقدر يعدّلها قبل تأكيد المراجعة (جولة ٣٤).
 * [title] هو المسمى الوظيفي للخبرة واسم الشهادة/الكورس.
 */
data class CvSuggestionFields(
    val level: SkillLevel? = null,
    val title: String? = null,
    val company: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val isCurrent: Boolean = false,
    val issuer: String? = null,
    val issueDate: String? = null
)"""),
    ("""data class CvSuggestion(
    val id: String,
    val type: CvSuggestionType,
    val title: String,
    val detail: String?,
    val decision: CvSuggestionDecision = CvSuggestionDecision.PENDING,
    val fields: CvSuggestionFields = CvSuggestionFields()
)""",
     """data class CvSuggestion(
    val id: String,
    val type: CvSuggestionType,
    val title: String,
    val detail: String?,
    val decision: CvSuggestionDecision = CvSuggestionDecision.PENDING,
    val fields: CvSuggestionFields = CvSuggestionFields()
) {
    /**
     * الاقتراح ناقصه بيانات بيشترطها السيرفر للتأكيد (نفس قاعدة review_cv_suggestions):
     * الخبرة محتاجة شركة ومسمى وبداية (ونهاية لو مش حالية)، والشهادة/الكورس محتاجين اسم.
     * قبول عنصر ناقص بيفتح المحرّر بدل ما يفشل.
     */
    val needsReview: Boolean
        get() = when (type) {
            CvSuggestionType.SKILL -> false
            CvSuggestionType.EXPERIENCE ->
                fields.company.isNullOrBlank() || fields.title.isNullOrBlank() ||
                    fields.startDate.isNullOrBlank() || (!fields.isCurrent && fields.endDate.isNullOrBlank())
            CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE -> fields.title.isNullOrBlank()
        }
}""")])

# ---------------------------------------------------------------- validator (new file)
put(MAIN + "/domain/validation/CvSuggestionValidator.kt", "CvSuggestionValidator", '''package com.example.alumni_connect_ai_redesign.domain.validation

import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType

/** أخطاء حقول محرّر الاقتراحات (جولة ٣٤ب). */
enum class CvFieldError {
    TITLE_REQUIRED,
    COMPANY_REQUIRED,
    START_REQUIRED,
    START_INVALID,
    END_REQUIRED,
    END_INVALID,
    END_BEFORE_START,
    ISSUE_DATE_INVALID
}

/**
 * تحقق حقول اقتراحات السيرة — دومين نقي (مفيش android ولا java.time، minSdk 24).
 * نفس قواعد السيرفر في review_cv_suggestions عشان التأكيد مايفشلش بعد التعديل.
 */
object CvSuggestionValidator {
    private val ISO_DATE = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    /** trim + تحويل الأرقام العربية (٠-٩) لإنجليزية + الفاضي لـ null. */
    fun normalize(fields: CvSuggestionFields): CvSuggestionFields = CvSuggestionFields(
        level = fields.level,
        title = clean(fields.title),
        company = clean(fields.company),
        startDate = clean(fields.startDate),
        endDate = clean(fields.endDate),
        isCurrent = fields.isCurrent,
        issuer = clean(fields.issuer),
        issueDate = clean(fields.issueDate)
    )

    fun validate(type: CvSuggestionType, fields: CvSuggestionFields): Set<CvFieldError> {
        val errors = LinkedHashSet<CvFieldError>()
        when (type) {
            CvSuggestionType.SKILL -> Unit
            CvSuggestionType.EXPERIENCE -> {
                if (fields.title.isNullOrBlank()) errors += CvFieldError.TITLE_REQUIRED
                if (fields.company.isNullOrBlank()) errors += CvFieldError.COMPANY_REQUIRED
                val start = fields.startDate
                if (start.isNullOrBlank()) {
                    errors += CvFieldError.START_REQUIRED
                } else if (!isValidDate(start)) {
                    errors += CvFieldError.START_INVALID
                }
                if (!fields.isCurrent) {
                    val end = fields.endDate
                    if (end.isNullOrBlank()) {
                        errors += CvFieldError.END_REQUIRED
                    } else if (!isValidDate(end)) {
                        errors += CvFieldError.END_INVALID
                    } else if (!start.isNullOrBlank() && isValidDate(start) && end < start) {
                        errors += CvFieldError.END_BEFORE_START
                    }
                }
            }
            CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE -> {
                if (fields.title.isNullOrBlank()) errors += CvFieldError.TITLE_REQUIRED
                val issue = fields.issueDate
                if (!issue.isNullOrBlank() && !isValidDate(issue)) {
                    errors += CvFieldError.ISSUE_DATE_INVALID
                }
            }
        }
        return errors
    }

    private fun clean(value: String?): String? {
        val mapped = value?.trim()?.map { ch ->
            if (ch in '٠'..'٩') '0' + (ch - '٠') else ch
        }?.joinToString("")
        return mapped?.takeIf { it.isNotEmpty() }
    }

    /** YYYY-MM-DD بقواعد التقويم الحقيقية (شهور وكبيسة) من غير java.time. */
    private fun isValidDate(value: String): Boolean {
        if (!ISO_DATE.matches(value)) return false
        val year = value.substring(0, 4).toIntOrNull() ?: return false
        val month = value.substring(5, 7).toIntOrNull() ?: return false
        val day = value.substring(8, 10).toIntOrNull() ?: return false
        if (month !in 1..12 || day < 1) return false
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        val daysInMonth = when (month) {
            2 -> if (leap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day <= daysInMonth
    }
}
''')

# ---------------------------------------------------------------- DTO
patch(MAIN + "/data/remote/dto/CvDtos.kt", "field_title", [
    ("""/** اقتراح في الشبكة. [level] مستوى المهارة (١..٥) — بيتملى من الـ payload بعد دمج التعديل. */
data class CvSuggestionDto(
    val id: String,
    val type: String,
    val title: String,
    val detail: String?,
    val decision: String,
    val level: Int? = null
)""",
     """/**
 * اقتراح في الشبكة. الحقول المسطحة ([level] و[field_title] و[company] ...) بتتملى من
 * الـ payload بعد دمج التعديل، و[field_title] هو المسمى الوظيفي للخبرة واسم الشهادة/الكورس.
 */
data class CvSuggestionDto(
    val id: String,
    val type: String,
    val title: String,
    val detail: String?,
    val decision: String,
    val level: Int? = null,
    val field_title: String? = null,
    val company: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val is_current: Boolean? = null,
    val issuer: String? = null,
    val issue_date: String? = null
)""")])

# ---------------------------------------------------------------- CvMapper
patch(MAIN + "/data/mapper/CvMapper.kt", "issueDate = dto.issue_date", [
    ("""        fields = CvSuggestionFields(
            level = dto.level?.toLong()?.let(ProfileRowMapper::levelFromRow)
        ),""",
     """        fields = CvSuggestionFields(
            level = dto.level?.toLong()?.let(ProfileRowMapper::levelFromRow),
            title = dto.field_title,
            company = dto.company,
            startDate = dto.start_date,
            endDate = dto.end_date,
            isCurrent = dto.is_current ?: false,
            issuer = dto.issuer,
            issueDate = dto.issue_date
        ),""")])

# ---------------------------------------------------------------- CvRowMapper
patch(MAIN + "/data/mapper/CvRowMapper.kt", "reviewCode", [
    ("""    /**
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
""",
     """    /**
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
"""),
    ("""        if (edit == null) return payload
        val out = LinkedHashMap(payload)
        if (kind == "SKILL") {
            val level = edit.level
            if (level == null) out.remove("level") else out["level"] = ProfileRowMapper.levelToRow(level)
        }
        return out
    }
""",
     """        if (edit == null) return payload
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
"""),
    ("""            level = if (type == "skill") AppRows.number(payload, "level")?.toInt() else null,
            decision = when (local) {""",
     """            level = if (type == "skill") AppRows.number(payload, "level")?.toInt() else null,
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
            decision = when (local) {""")])

# ---------------------------------------------------------------- RealCvRepository
patch(MAIN + "/data/repository/RealCvRepository.kt", "reviewCode", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator\n"),
    ("""        // Same rule the server enforces on confirm: stop an incomplete EXPERIENCE here, so the whole
        // review call does not fail later on one item the user cannot fix (no edit form yet).
        if (decision == CvSuggestionDecision.ACCEPTED && !CvRowMapper.canConfirm(target)) {
            return AppResult.Failure(AppError.Validation(EXPERIENCE_REVIEW_CODE))
        }
""",
     """        // Same rule the server enforces on confirm, on the payload merged with the pending edit.
        // The screen opens the editor for a needs-review item, so this fires only on stale state.
        if (decision == CvSuggestionDecision.ACCEPTED) {
            val edit = synchronized(lock) { edits[cvId]?.get(suggestionId) }
            if (!CvRowMapper.canConfirm(target, edit)) {
                return AppResult.Failure(AppError.Validation(CvRowMapper.reviewCode(AppRows.text(target, "kind"))))
            }
        }
"""),
    ("""    /**
     * تعديل مستوى مهارة مقترحة (جولة ٣٤أ). بيتخزن محليًا زي القرارات وبيتبعت جوّه
     * الـ payload مع "تأكيد المراجعة". مفيش تحقق تاني: المستوى قيمة من ثلاثة.
     */
    override suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> {
        if (!AppRows.isUuid(cvId) || !AppRows.isUuid(suggestionId)) return notFound()
        if (fields.level == null) return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        // جولة ٣٤أ: مستوى المهارة بس اللي بيتعدّل؛ الخبرة والشهادات في ٣٤ب.
        if (AppRows.text(target, "kind") != "SKILL") {
            return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        }
        synchronized(lock) { edits.getOrPut(cvId) { HashMap() }[suggestionId] = fields }
        return AppResult.Success(buildSet(cvId, loaded.first, loaded.second))
    }
""",
     """    /**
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
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        val type = when (AppRows.text(target, "kind")) {
            "SKILL" -> CvSuggestionType.SKILL
            "EXPERIENCE" -> CvSuggestionType.EXPERIENCE
            "CERTIFICATION" -> CvSuggestionType.CERTIFICATION
            "COURSE" -> CvSuggestionType.COURSE
            else -> return notFound()
        }
        val normalized = CvSuggestionValidator.normalize(fields)
        if (CvSuggestionValidator.validate(type, normalized).isNotEmpty() ||
            (type == CvSuggestionType.SKILL && normalized.level == null)
        ) {
            return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        }
        synchronized(lock) { edits.getOrPut(cvId) { HashMap() }[suggestionId] = normalized }
        return AppResult.Success(buildSet(cvId, loaded.first, loaded.second))
    }
""")])

# ---------------------------------------------------------------- FakeCvRepository
patch(MAIN + "/data/repository/FakeCvRepository.kt", "withFields", [
    ("import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n",
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields\n"
     "import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType\n"
     "import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator\n"),
    ("""    override suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val level = fields.level ?: throw TransportFailure(TransportError.Validation(FIELDS_INVALID))
        val current = suggestions[cvId].orEmpty()
        if (current.none { it.id == suggestionId }) {
            throw TransportFailure(TransportError.NotFound())
        }
        suggestions = suggestions + (
            cvId to current.map {
                if (it.id == suggestionId) it.copy(level = ProfileRowMapper.levelToRow(level)) else it
            }
            )

        val file = files.firstOrNull { it.id == cvId }
            ?: throw TransportFailure(TransportError.NotFound())
        CvMapper.toDomain(
            CvSuggestionSetDto(
                cv_id = cvId,
                file_name = file.file_name,
                suggestions = suggestions[cvId].orEmpty()
            )
        )
    }
""",
     """    override suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val current = suggestions[cvId].orEmpty()
        val target = current.firstOrNull { it.id == suggestionId }
            ?: throw TransportFailure(TransportError.NotFound())
        val domainType = when (target.type) {
            "skill" -> CvSuggestionType.SKILL
            "experience" -> CvSuggestionType.EXPERIENCE
            "certification" -> CvSuggestionType.CERTIFICATION
            else -> CvSuggestionType.COURSE
        }
        val normalized = CvSuggestionValidator.normalize(fields)
        if (CvSuggestionValidator.validate(domainType, normalized).isNotEmpty() ||
            (domainType == CvSuggestionType.SKILL && normalized.level == null)
        ) {
            throw TransportFailure(TransportError.Validation(FIELDS_INVALID))
        }
        suggestions = suggestions + (
            cvId to current.map {
                if (it.id == suggestionId) it.withFields(normalized) else it
            }
            )

        val file = files.firstOrNull { it.id == cvId }
            ?: throw TransportFailure(TransportError.NotFound())
        CvMapper.toDomain(
            CvSuggestionSetDto(
                cv_id = cvId,
                file_name = file.file_name,
                suggestions = suggestions[cvId].orEmpty()
            )
        )
    }

    /** تطبيق التعديل على الـ DTO: عنوان الخبرة الظاهر بيبقى "المسمى · الشركة". */
    private fun CvSuggestionDto.withFields(fields: CvSuggestionFields): CvSuggestionDto = copy(
        title = when (type) {
            "experience" -> listOfNotNull(fields.title, fields.company)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
                .ifEmpty { title }
            "certification", "course" -> fields.title ?: title
            else -> title
        },
        level = fields.level?.let(ProfileRowMapper::levelToRow) ?: level,
        field_title = fields.title ?: field_title,
        company = fields.company ?: company,
        start_date = fields.startDate ?: start_date,
        end_date = if (fields.isCurrent) null else (fields.endDate ?: end_date),
        is_current = if (type == "experience") fields.isCurrent else is_current,
        issuer = fields.issuer ?: issuer,
        issue_date = fields.issueDate ?: issue_date
    )
"""),
    ("""        CvSuggestionDto(
            id = "sug-intern",
            type = "experience",
            title = "Data Intern · Nile Analytics",
            detail = "EXPERIENCE · 2025–2026",
            decision = DECISION_PENDING
        ),""",
     """        CvSuggestionDto(
            id = "sug-intern",
            type = "experience",
            title = "Data Intern · Nile Analytics",
            detail = "EXPERIENCE · 2025–2026",
            decision = DECISION_PENDING,
            field_title = "Data Intern",
            company = "Nile Analytics",
            start_date = "2025-01-01",
            // تاريخ النهاية فاضي عمدًا: العنصر ناقص فيظهر "بيانات ناقصة" وبيفتح المحرّر.
            end_date = null,
            is_current = false
        ),"""),
    ("""        CvSuggestionDto(
            id = "sug-gcert",
            type = "certification",
            title = "Google Data Analytics",
            detail = "CERTIFICATION",
            decision = DECISION_PENDING
        ),""",
     """        CvSuggestionDto(
            id = "sug-gcert",
            type = "certification",
            title = "Google Data Analytics",
            detail = "CERTIFICATION",
            decision = DECISION_PENDING,
            field_title = "Google Data Analytics"
        ),"""),
    ("""        CvSuggestionDto(
            id = "sug-python",
            type = "course",
            title = "Python for Data",
            detail = "COURSE",
            decision = DECISION_PENDING
        )""",
     """        CvSuggestionDto(
            id = "sug-python",
            type = "course",
            title = "Python for Data",
            detail = "COURSE",
            decision = DECISION_PENDING,
            field_title = "Python for Data"
        )""")])

# ---------------------------------------------------------------- ViewModel
patch(MAIN + "/feature/cv/presentation/CvSuggestionsViewModel.kt", "onEditorChange", [
    ("import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository\n",
     "import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository\n"
     "import com.example.alumni_connect_ai_redesign.domain.validation.CvFieldError\n"
     "import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator\n"),
    ("""/** حالة محرّر اقتراح واحد (جولة ٣٤أ: مستوى المهارة). */
data class CvEditorState(
    val suggestionId: String,
    val type: CvSuggestionType,
    val level: SkillLevel,
    val isSaving: Boolean = false
)""",
     """/** حالة محرّر اقتراح واحد (جولة ٣٤). [title] هو المسمى الوظيفي للخبرة واسم الشهادة/الكورس. */
data class CvEditorState(
    val suggestionId: String,
    val type: CvSuggestionType,
    val level: SkillLevel,
    val title: String = "",
    val company: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val isCurrent: Boolean = false,
    val issuer: String = "",
    val issueDate: String = "",
    val errors: Set<CvFieldError> = emptySet(),
    val isSaving: Boolean = false
)"""),
    ("""    /** فتح المحرّر لاقتراح (جولة ٣٤أ: المهارات بس). */
    fun onEditRequested(suggestionId: String) {
        val suggestion = mutableState.value.set?.suggestions?.firstOrNull { it.id == suggestionId } ?: return
        if (suggestion.type != CvSuggestionType.SKILL) return
        mutableState.update {
            it.copy(
                editor = CvEditorState(
                    suggestionId = suggestion.id,
                    type = suggestion.type,
                    // السيرفر بيفترض ١ (مبتدئ) لما مفيش مستوى متخزن.
                    level = suggestion.fields.level ?: SkillLevel.BEGINNER
                )
            )
        }
    }

    fun onEditorLevelChange(level: SkillLevel) {
        mutableState.update { it.copy(editor = it.editor?.copy(level = level)) }
    }
""",
     """    /** فتح المحرّر لاقتراح، مهيأ بالقيم الحالية (المستوى الافتراضي مبتدئ زي السيرفر). */
    fun onEditRequested(suggestionId: String) {
        val suggestion = mutableState.value.set?.suggestions?.firstOrNull { it.id == suggestionId } ?: return
        mutableState.update {
            it.copy(
                editor = CvEditorState(
                    suggestionId = suggestion.id,
                    type = suggestion.type,
                    level = suggestion.fields.level ?: SkillLevel.BEGINNER,
                    title = suggestion.fields.title.orEmpty(),
                    company = suggestion.fields.company.orEmpty(),
                    startDate = suggestion.fields.startDate.orEmpty(),
                    endDate = suggestion.fields.endDate.orEmpty(),
                    isCurrent = suggestion.fields.isCurrent,
                    issuer = suggestion.fields.issuer.orEmpty(),
                    issueDate = suggestion.fields.issueDate.orEmpty()
                )
            )
        }
    }

    /** تعديل أي حقل في المحرّر — بيمسح أخطاء التحقق الظاهرة. */
    fun onEditorChange(next: CvEditorState) {
        mutableState.update { it.copy(editor = next.copy(errors = emptySet())) }
    }
"""),
    ("""    /** حفظ التعديل — مش قبول: القرار بيفضل معلّق لحد ما المستخدم يختار قبول أو رفض. */
    fun onEditorSave() {
        val editor = mutableState.value.editor ?: return
        if (editor.isSaving) return
        mutableState.update { it.copy(editor = editor.copy(isSaving = true), actionError = null) }

        viewModelScope.launch {
            when (
                val result = cvRepository.editSuggestion(
                    cvId = cvId,
                    suggestionId = editor.suggestionId,
                    fields = CvSuggestionFields(level = editor.level)
                )
            ) {""",
     """    /** حفظ التعديل — مش قبول: القرار بيفضل معلّق. التحقق هنا بنفس قواعد السيرفر. */
    fun onEditorSave() {
        val editor = mutableState.value.editor ?: return
        if (editor.isSaving) return
        val fields = CvSuggestionValidator.normalize(
            CvSuggestionFields(
                level = editor.level,
                title = editor.title,
                company = editor.company,
                startDate = editor.startDate,
                endDate = editor.endDate,
                isCurrent = editor.isCurrent,
                issuer = editor.issuer,
                issueDate = editor.issueDate
            )
        )
        val errors = CvSuggestionValidator.validate(editor.type, fields)
        if (errors.isNotEmpty()) {
            mutableState.update { it.copy(editor = editor.copy(errors = errors)) }
            return
        }
        mutableState.update { it.copy(editor = editor.copy(isSaving = true, errors = emptySet()), actionError = null) }

        viewModelScope.launch {
            when (
                val result = cvRepository.editSuggestion(
                    cvId = cvId,
                    suggestionId = editor.suggestionId,
                    fields = fields
                )
            ) {"""),
    ("""    fun onDecide(suggestionId: String, decision: CvSuggestionDecision) {
        if (mutableState.value.isDeciding) return
        mutableState.update { it.copy(isDeciding = true, actionError = null) }""",
     """    fun onDecide(suggestionId: String, decision: CvSuggestionDecision) {
        if (mutableState.value.isDeciding) return
        // عنصر ناقص بيانات بيشترطها السيرفر؟ القبول بيفتح المحرّر لاستكمالها.
        if (decision == CvSuggestionDecision.ACCEPTED) {
            val suggestion = mutableState.value.set?.suggestions?.firstOrNull { it.id == suggestionId }
            if (suggestion?.needsReview == true) {
                onEditRequested(suggestionId)
                return
            }
        }
        mutableState.update { it.copy(isDeciding = true, actionError = null) }""")])

# ---------------------------------------------------------------- screen
patch(MAIN + "/feature/cv/presentation/CvSuggestionsScreen.kt", "cvs_needs_review", [
    ("        onEditorLevelChange = viewModel::onEditorLevelChange,\n",
     "        onEditorChange = viewModel::onEditorChange,\n"),
    ("    onEditorLevelChange: (SkillLevel) -> Unit,\n",
     "    onEditorChange: (CvEditorState) -> Unit,\n"),
    ("""        CvSuggestionEditorDialog(
            editor = editor,
            onLevelChange = onEditorLevelChange,
            onDismiss = onEditorDismiss,
            onSave = onEditorSave
        )""",
     """        CvSuggestionEditorDialog(
            editor = editor,
            onEditorChange = onEditorChange,
            onDismiss = onEditorDismiss,
            onSave = onEditorSave
        )"""),
    ("""            if (suggestion.type == CvSuggestionType.SKILL) {
                Text(
                    text = appString(
                        R.string.cvs_level_value,
                        appString(cvSkillLevelLabelRes(suggestion.fields.level ?: SkillLevel.BEGINNER))
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = AppFontFamily.mono,
                        letterSpacing = 0.9.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(
                            role = Role.Button,
                            onClick = { onEdit(suggestion.id) }
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = appString(R.string.cvs_edit),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = AppTokens.Clay
                    )
                }
            }""",
     """            if (suggestion.type == CvSuggestionType.SKILL) {
                Text(
                    text = appString(
                        R.string.cvs_level_value,
                        appString(cvSkillLevelLabelRes(suggestion.fields.level ?: SkillLevel.BEGINNER))
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = AppFontFamily.mono,
                        letterSpacing = 0.9.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (suggestion.needsReview) {
                Text(
                    text = appString(R.string.cvs_needs_review),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = AppTokens.Clay,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(
                        role = Role.Button,
                        onClick = { onEdit(suggestion.id) }
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = appString(R.string.cvs_edit),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = AppTokens.Clay
                )
            }""")])

# ---------------------------------------------------------------- editor dialog (rewrite)
put(MAIN + "/feature/cv/presentation/CvSuggestionEditor.kt", "cvs_field_company", '''package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppChip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.validation.CvFieldError

/**
 * حوار تعديل اقتراح (جولة ٣٤).
 *
 * المهارة: شرائح المستوى. الخبرة: الشركة والمسمى وتاريخي البداية والنهاية وشريحة
 * "وظيفتي الحالية" (بتلغي حقل النهاية). الشهادة/الكورس: الاسم والجهة وتاريخ الإصدار
 * (الأخيران اختياريان). التصميم مفيهوش شاشة تعديل، فالحوار بيتبع نمط حوارات الملف
 * الشخصي، والتحقق بيظهر تحت كل حقل قبل الإرسال.
 */
@Composable
fun CvSuggestionEditorDialog(
    editor: CvEditorState,
    onEditorChange: (CvEditorState) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val palette = LocalAppPalette.current
    val titleRes = when (editor.type) {
        CvSuggestionType.SKILL -> R.string.cvs_editor_title_skill
        CvSuggestionType.EXPERIENCE -> R.string.cvs_editor_title_experience
        CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE -> R.string.cvs_editor_title_credential
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(titleRes),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when (editor.type) {
                    CvSuggestionType.SKILL -> CvSkillLevelEditor(editor, onEditorChange)
                    CvSuggestionType.EXPERIENCE -> CvExperienceEditor(editor, onEditorChange)
                    CvSuggestionType.CERTIFICATION, CvSuggestionType.COURSE ->
                        CvCredentialEditor(editor, onEditorChange)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !editor.isSaving) {
                Text(
                    text = appString(R.string.pf_dialog_save),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.pf_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.inkSecondary
                )
            }
        }
    )
}

/** نص خطأ حقل من مجموعة الأخطاء الظاهرة: ناقص / تاريخ غلط / نهاية قبل بداية. */
@Composable
private fun cvFieldErrorText(errors: Set<CvFieldError>, vararg codes: CvFieldError): String? {
    val hit = codes.firstOrNull { it in errors } ?: return null
    return when (hit) {
        CvFieldError.END_BEFORE_START -> appString(R.string.cv_err_date_range)
        CvFieldError.START_INVALID, CvFieldError.END_INVALID, CvFieldError.ISSUE_DATE_INVALID ->
            appString(R.string.cvs_err_date)
        else -> appString(R.string.pf_required)
    }
}

@Composable
private fun CvSkillLevelEditor(editor: CvEditorState, onEditorChange: (CvEditorState) -> Unit) {
    Text(
        text = appString(R.string.skills_level),
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = LocalAppPalette.current.inkSecondary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SkillLevel.entries.forEach { candidate ->
            // الشريحة ٣٦dp، ومساحة اللمس ٤٨dp حوالينها.
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { onEditorChange(editor.copy(level = candidate)) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppChip(
                    text = appString(cvSkillLevelLabelRes(candidate)),
                    active = candidate == editor.level,
                    showCheck = candidate == editor.level
                )
            }
        }
    }
}

@Composable
private fun CvExperienceEditor(editor: CvEditorState, onEditorChange: (CvEditorState) -> Unit) {
    AppTextField(
        value = editor.company,
        onValueChange = { onEditorChange(editor.copy(company = it)) },
        label = appString(R.string.cvs_field_company),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.COMPANY_REQUIRED),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.title,
        onValueChange = { onEditorChange(editor.copy(title = it)) },
        label = appString(R.string.cvs_field_job_title),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.TITLE_REQUIRED),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.startDate,
        onValueChange = { onEditorChange(editor.copy(startDate = it)) },
        label = appString(R.string.cvs_field_start),
        placeholder = appString(R.string.cvs_date_hint),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.START_REQUIRED, CvFieldError.START_INVALID),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    // شريحة "وظيفتي الحالية" بمساحة لمس ٤٨dp — بتخفي حقل تاريخ النهاية.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clickable(
                role = Role.Checkbox,
                onClick = { onEditorChange(editor.copy(isCurrent = !editor.isCurrent)) }
            )
            .padding(bottom = 12.dp)
    ) {
        AppChip(
            text = appString(R.string.cvs_field_current),
            active = editor.isCurrent,
            showCheck = editor.isCurrent
        )
    }
    if (!editor.isCurrent) {
        AppTextField(
            value = editor.endDate,
            onValueChange = { onEditorChange(editor.copy(endDate = it)) },
            label = appString(R.string.cvs_field_end),
            placeholder = appString(R.string.cvs_date_hint),
            errorMessage = cvFieldErrorText(
                editor.errors,
                CvFieldError.END_REQUIRED,
                CvFieldError.END_INVALID,
                CvFieldError.END_BEFORE_START
            )
        )
    }
}

@Composable
private fun CvCredentialEditor(editor: CvEditorState, onEditorChange: (CvEditorState) -> Unit) {
    AppTextField(
        value = editor.title,
        onValueChange = { onEditorChange(editor.copy(title = it)) },
        label = appString(R.string.cvs_field_cert_title),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.TITLE_REQUIRED),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.issuer,
        onValueChange = { onEditorChange(editor.copy(issuer = it)) },
        label = appString(R.string.cvs_field_issuer),
        optionalLabel = appString(R.string.pf_optional),
        modifier = Modifier.padding(bottom = 12.dp)
    )
    AppTextField(
        value = editor.issueDate,
        onValueChange = { onEditorChange(editor.copy(issueDate = it)) },
        label = appString(R.string.cvs_field_issue_date),
        optionalLabel = appString(R.string.pf_optional),
        placeholder = appString(R.string.cvs_date_hint),
        errorMessage = cvFieldErrorText(editor.errors, CvFieldError.ISSUE_DATE_INVALID)
    )
}
''')

# ---------------------------------------------------------------- strings
patch("app/src/main/res/values/strings.xml", 'name="cvs_field_company"', [
    ("""    <string name="cv_err_experience_review">This experience is missing a company, a title or a start date, so it cannot be confirmed. Reject it or add it manually.</string>""",
     """    <string name="cv_err_experience_review">This experience is missing a company, a title or a start date. Tap Edit to fill in the missing details, or reject it.</string>"""),
    ("""    <string name="cv_err_credential_review">This item has no title, so it cannot be confirmed.</string>""",
     """    <string name="cv_err_credential_review">This item has no title. Tap Edit to add one, or reject it.</string>"""),
    ("</resources>",
     '''    <string name="cvs_editor_title_experience">Edit experience</string>
    <string name="cvs_editor_title_credential">Edit details</string>
    <string name="cvs_needs_review">Missing details. Tap Edit to complete them.</string>
    <string name="cvs_field_company">Company</string>
    <string name="cvs_field_job_title">Job title</string>
    <string name="cvs_field_start">Start date</string>
    <string name="cvs_field_end">End date</string>
    <string name="cvs_field_current">This is my current job</string>
    <string name="cvs_field_cert_title">Title</string>
    <string name="cvs_field_issuer">Issuer</string>
    <string name="cvs_field_issue_date">Issue date</string>
    <string name="cvs_date_hint">YYYY-MM-DD</string>
    <string name="cvs_err_date">Enter the date as YYYY-MM-DD, for example 2025-01-31.</string>
</resources>''')])

patch("app/src/main/res/values-ar/strings.xml", 'name="cvs_field_company"', [
    ("""    <string name="cv_err_experience_review">الخبرة دي ناقصها شركة أو مسمى أو تاريخ بداية، فمينفعش تتأكد. ارفضها أو ضيفها يدوي.</string>""",
     """    <string name="cv_err_experience_review">الخبرة دي ناقصها شركة أو مسمى أو تاريخ بداية. اضغط تعديل وكمّل البيانات الناقصة، أو ارفضها.</string>"""),
    ("""    <string name="cv_err_credential_review">العنصر ده من غير عنوان، فمينفعش يتأكد.</string>""",
     """    <string name="cv_err_credential_review">العنصر ده من غير عنوان. اضغط تعديل وضيفه، أو ارفضه.</string>"""),
    ("</resources>",
     '''    <string name="cvs_editor_title_experience">تعديل الخبرة</string>
    <string name="cvs_editor_title_credential">تعديل البيانات</string>
    <string name="cvs_needs_review">بيانات ناقصة. اضغط تعديل لاستكمالها.</string>
    <string name="cvs_field_company">الشركة</string>
    <string name="cvs_field_job_title">المسمى الوظيفي</string>
    <string name="cvs_field_start">تاريخ البداية</string>
    <string name="cvs_field_end">تاريخ النهاية</string>
    <string name="cvs_field_current">دي وظيفتي الحالية</string>
    <string name="cvs_field_cert_title">الاسم</string>
    <string name="cvs_field_issuer">الجهة</string>
    <string name="cvs_field_issue_date">تاريخ الإصدار</string>
    <string name="cvs_date_hint">YYYY-MM-DD</string>
    <string name="cvs_err_date">اكتب التاريخ بالشكل YYYY-MM-DD، مثال 2025-01-31.</string>
</resources>''')])

# ---------------------------------------------------------------- tests: validator (new file)
put(TEST + "/domain/CvSuggestionValidatorTest.kt", "CvSuggestionValidatorTest", '''package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.validation.CvFieldError
import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحقق حقول محرّر اقتراحات السيرة (جولة ٣٤ب). */
class CvSuggestionValidatorTest {

    private val feature = "CvSuggestionValidator"

    @Test
    fun normalizeTrimsConvertsArabicDigitsAndDropsBlanks() {
        val normalized = CvSuggestionValidator.normalize(
            CvSuggestionFields(company = "  Nile Labs  ", startDate = "٢٠٢٤-٠١-٠١", endDate = "   ")
        )
        TerminalReport.expectEquals(feature, "Nile Labs", normalized.company)
        TerminalReport.expectEquals(feature, "2024-01-01", normalized.startDate)
        TerminalReport.expectEquals(feature, null, normalized.endDate)
        TerminalReport.step(feature, "normalize")
    }

    @Test
    fun experienceNeedsCompanyTitleStartAndEndUnlessCurrent() {
        val base = CvSuggestionFields(
            title = "Intern",
            company = "Co",
            startDate = "2024-01-01",
            endDate = "2024-08-31"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base).isEmpty(),
            "a complete experience passes"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(company = null))
                .contains(CvFieldError.COMPANY_REQUIRED),
            "company is required"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(endDate = null))
                .contains(CvFieldError.END_REQUIRED),
            "end is required unless current"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(endDate = null, isCurrent = true)).isEmpty(),
            "a current job needs no end date"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(endDate = "2023-12-31"))
                .contains(CvFieldError.END_BEFORE_START),
            "end before start"
        )
        TerminalReport.step(feature, "experience rules")
    }

    @Test
    fun datesFollowTheRealCalendar() {
        val bad = CvSuggestionFields(title = "x", company = "y", startDate = "2023-02-29", endDate = "2024-01-01")
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, bad).contains(CvFieldError.START_INVALID),
            "Feb 29 on a non-leap year is invalid"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, bad.copy(startDate = "2024-02-29")).isEmpty(),
            "Feb 29 on a leap year passes"
        )
        TerminalReport.step(feature, "calendar")
    }

    @Test
    fun credentialNeedsATitleAndAValidOptionalIssueDate() {
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.CERTIFICATION, CvSuggestionFields())
                .contains(CvFieldError.TITLE_REQUIRED),
            "title is required"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.COURSE, CvSuggestionFields(title = "P", issueDate = "2024-13-01"))
                .contains(CvFieldError.ISSUE_DATE_INVALID),
            "month 13 is invalid"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(
                CvSuggestionType.CERTIFICATION,
                CvSuggestionFields(title = "AWS", issueDate = "2024-01-31")
            ).isEmpty(),
            "a complete credential passes"
        )
        TerminalReport.step(feature, "credential rules")
    }
}
''')

# ---------------------------------------------------------------- tests: real repository
patch(TEST + "/repository/RealCvRepositoryTest.kt", "anExperienceEditFixesAnIncompleteRow", [
    ("""        TerminalReport.step(feature, "edit validation")
    }
}""",
     """        TerminalReport.step(feature, "edit validation")
    }

    @Test
    fun anExperienceEditFixesAnIncompleteRowAndIsSentOnConfirm() = runBlocking<Unit> {
        val rows = \"\"\"[{"id":"$s2","kind":"EXPERIENCE","status":"PENDING",
            "payload":{"job_title":"Backend Intern","start_date":"2024-01-01","raw_text":"x","confidence":0.5}}]\"\"\"
        val transport = ScriptedTransport()
            .respond(200, doc).respond(200, rows)
            .respond(200, doc).respond(200, rows)
            .respond(200, rows)
            .respond(200, \"\"\"{"confirmed":1}\"\"\")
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
        val body = transport.requests[5].body
        TerminalReport.expectTrue(feature, body.contains("\\"payload\\":{"), "an edited row carries a payload")
        TerminalReport.expectTrue(feature, body.contains("\\"company_name\\":\\"Nile Labs\\""), "the edited company is sent")
        TerminalReport.expectTrue(feature, body.contains("\\"end_date\\":\\"2024-08-31\\""), "the edited end date is sent")
        TerminalReport.expectTrue(feature, body.contains("\\"is_current\\":false"), "the current flag is sent")
        TerminalReport.step(feature, "confirm sends the merged experience payload")
    }

    @Test
    fun aCredentialWithoutATitleCannotBeAccepted() = runBlocking<Unit> {
        val rows = \"\"\"[{"id":"$s3","kind":"CERTIFICATION","status":"PENDING",
            "payload":{"issuer":"AWS","raw_text":"aws cert","confidence":0.9}}]\"\"\"
        val transport = ScriptedTransport().respond(200, doc).respond(200, rows)
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("CV_CREDENTIAL_NEEDS_REVIEW"),
            failureOf(repo(transport).decideSuggestion(cv1, s3, CvSuggestionDecision.ACCEPTED))
        )
        TerminalReport.step(feature, "credential without a title is blocked")
    }
}""")])

# ---------------------------------------------------------------- tests: fake repository
patch(TEST + "/repository/FakeCvRepositoryTest.kt", "editSuggestionStoresExperienceFields", [
    ("""    @Test
    fun emptyScenarioReturnsNoFiles() = runBlocking<Unit> {""",
     """    @Test
    fun editSuggestionStoresExperienceFields() = runBlocking<Unit> {
        val repo = FakeCvRepository(TestDispatchers, latencyMillis = 0L)
        val set = ok(feature, "editSuggestion(experience)") {
            repo.editSuggestion(
                FakeCvRepository.CV_ACTIVE_ID,
                "sug-intern",
                CvSuggestionFields(
                    title = "Data Intern",
                    company = "New Co",
                    startDate = "2025-01-01",
                    isCurrent = true
                )
            )
        }
        val item = set.suggestions.first { it.id == "sug-intern" }
        TerminalReport.expectEquals(feature, "New Co", item.fields.company)
        TerminalReport.expectEquals(feature, "Data Intern · New Co", item.title)
        TerminalReport.expectTrue(feature, item.fields.isCurrent, "the current flag is stored")
        TerminalReport.expectEquals(feature, null, item.fields.endDate)
        TerminalReport.expectTrue(feature, !item.needsReview, "a complete current job is confirmable")
        TerminalReport.step(feature, "experience edit")
    }

    @Test
    fun emptyScenarioReturnsNoFiles() = runBlocking<Unit> {""")])

# ---------------------------------------------------------------- tests: view model
patch(TEST + "/viewmodel/CvSuggestionsViewModelTest.kt", "acceptingAnIncompleteItemOpensTheEditor", [
    ("""        vm.onEditorLevelChange(SkillLevel.ADVANCED)
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, vm.state.value.editor?.level)""",
     """        val opened = vm.state.value.editor!!
        vm.onEditorChange(opened.copy(level = SkillLevel.ADVANCED))
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, vm.state.value.editor?.level)"""),
    ("""    @Test
    fun confirmingReportsTheAcceptedCount() = runTest(dispatcher) {""",
     """    @Test
    fun acceptingAnIncompleteItemOpensTheEditor() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val item = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.EXPERIENCE }
        TerminalReport.expectTrue(feature, item.needsReview, "the fake experience is missing its end date")
        vm.onDecide(item.id, CvSuggestionDecision.ACCEPTED)
        advanceUntilIdle()
        val editor = vm.state.value.editor
        TerminalReport.expectTrue(feature, editor != null, "accepting a needs-review item opens the editor")
        TerminalReport.expectEquals(feature, item.id, editor?.suggestionId)
        TerminalReport.expectEquals(
            feature,
            CvSuggestionDecision.PENDING,
            vm.state.value.set!!.suggestions.first { it.id == item.id }.decision
        )
        TerminalReport.step(feature, "accept -> editor instead of a server error")
    }

    @Test
    fun savingAnExperienceEditMakesItConfirmable() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val item = vm.state.value.set!!.suggestions.first { it.type == CvSuggestionType.EXPERIENCE }
        vm.onEditRequested(item.id)
        val editor = vm.state.value.editor!!
        vm.onEditorSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.editor?.errors?.isNotEmpty() == true,
            "a missing end date shows a validation error and no save happens"
        )
        vm.onEditorChange(editor.copy(endDate = "2026-01-01"))
        vm.onEditorSave()
        advanceUntilIdle()
        TerminalReport.expectTrue(feature, vm.state.value.editor == null, "a valid edit saves and closes")
        val after = vm.state.value.set!!.suggestions.first { it.id == item.id }
        TerminalReport.expectTrue(feature, !after.needsReview, "the item is complete after the edit")
        TerminalReport.expectEquals(feature, "2026-01-01", after.fields.endDate)
        vm.onDecide(item.id, CvSuggestionDecision.ACCEPTED)
        advanceUntilIdle()
        TerminalReport.expectEquals(
            feature,
            CvSuggestionDecision.ACCEPTED,
            vm.state.value.set!!.suggestions.first { it.id == item.id }.decision
        )
        TerminalReport.step(feature, "edit -> save -> accept")
    }

    @Test
    fun confirmingReportsTheAcceptedCount() = runTest(dispatcher) {""")])

# ---------------------------------------------------------------- README (optional)
README = "README.txt"
if os.path.exists(README):
    text = open(README, encoding="utf-8").read()
    if "الجولة ٣٤ب" in text:
        print("already  " + README)
    else:
        text += """
الجولة ٣٤ب — تعديل الخبرة والشهادات قبل التأكيد
================================================
- عنصر ناقص بيانات بيشترطها السيرفر (خبرة من غير شركة/مسمى/بداية/نهاية، أو شهادة
  من غير اسم) بيظهر تحته "بيانات ناقصة"، والقبول بيفتح المحرّر بدل ما يفشل.
- المحرّر: الخبرة (شركة، مسمى، بداية، نهاية، شريحة "وظيفتي الحالية") والشهادة/الكورس
  (اسم، جهة، تاريخ إصدار). تحقق فوري: حقول مطلوبة، تاريخ حقيقي YYYY-MM-DD (من غير
  java.time)، والنهاية مش قبل البداية.
- التعديل بيتبعت مدموجًا في payload القرار مع "تأكيد المراجعة"، والأرقام العربية
  بتتحول لإنجليزية قبل الحفظ. حفظ التعديل مش قبول.
- ملاحظة: خبرة "Data Intern" في البيانات التجريبية ناقصة تاريخ النهاية عمدًا عشان
  تظهر الحالة دي.
"""
        open(README, "w", encoding="utf-8").write(text)
        changed.append(README)
        print("patched  " + README)

print("")
print("Done. %d file(s) written. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
print("  ./gradlew :app:installDebug --no-configuration-cache 2>&1 | grep -E '^e:|BUILD|FAILED' | head")
