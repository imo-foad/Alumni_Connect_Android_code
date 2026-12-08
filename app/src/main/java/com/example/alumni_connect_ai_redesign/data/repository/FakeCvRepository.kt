package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CvMapper
import com.example.alumni_connect_ai_redesign.data.mapper.ProfileRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvFileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionSetDto
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: ملفان زي الإطار ٢١ وأربع اقتراحات زي ٢٢.
 * - [EMPTY]: مفيش ملفات.
 * - [ERROR]: فشل شبكة.
 */
enum class CvScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للسيرة الذاتية.
 *
 * بيحمل الحالة في الذاكرة (DTOs) وبيعدّي كل رد على الـ mapper، فأي تغيير في
 * شكل الشبكة بيقف عند الـ mapper. القبول والرفض والتأكيد أوامر بترجّع الحالة
 * الجديدة.
 */
class FakeCvRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 450L,
    private val scenario: CvScenario = CvScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() }
) : CvRepository {

    private var files: List<CvFileDto> = defaultFiles()
    private var suggestions: Map<String, List<CvSuggestionDto>> = defaultSuggestions()

    override suspend fun loadFiles(): AppResult<List<CvFile>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (scenario == CvScenario.EMPTY) return@apiCall emptyList<CvFile>()
        files.map { CvMapper.toDomain(it) }
    }

    override suspend fun uploadCv(fileName: String, sizeKb: Int, source: String?): AppResult<List<CvFile>> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val uploaded = CvFileDto(
                id = "cv-" + now(),
                file_name = fileName,
                size_kb = sizeKb,
                uploaded_at = Iso8601.format(now()),
                status = STATUS_UNPARSED
            )
            files = files + uploaded
            suggestions = suggestions + (uploaded.id to defaultSuggestionDtos())
            files.map { CvMapper.toDomain(it) }
        }

    override suspend fun replaceCv(
        cvId: String,
        fileName: String,
        sizeKb: Int,
        source: String?
    ): AppResult<List<CvFile>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val target = files.firstOrNull { it.id == cvId }
            ?: throw TransportFailure(TransportError.NotFound())
        if (fileName.isBlank()) throw TransportFailure(TransportError.Validation("empty_name"))

        // نفس المعرّف، محتوى جديد: الاسم والحجم والتاريخ بيتغيّروا والحالة
        // بترجع "لم تُحلَّل" لحد ما يتحلّل من جديد.
        val replaced = target.copy(
            file_name = fileName,
            size_kb = sizeKb,
            uploaded_at = Iso8601.format(now()),
            status = STATUS_UNPARSED
        )
        files = files.map { if (it.id == cvId) replaced else it }
        suggestions = suggestions + (cvId to defaultSuggestionDtos())
        files.map { CvMapper.toDomain(it) }
    }

    override suspend fun deleteCv(cvId: String): AppResult<List<CvFile>> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        if (files.none { it.id == cvId }) throw TransportFailure(TransportError.NotFound())
        files = files.filterNot { it.id == cvId }
        suggestions = suggestions - cvId
        files.map { CvMapper.toDomain(it) }
    }

    override suspend fun analyzeCv(cvId: String): AppResult<String> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val target = files.firstOrNull { it.id == cvId }
            ?: throw TransportFailure(TransportError.NotFound())
        if (target.status == STATUS_UNPARSED) {
            // التحليل بيحوّل الملف لمحلَّل — الاقتراحات بقت جاهزة للمراجعة.
            files = files.map {
                if (it.id == cvId) it.copy(status = STATUS_ACTIVE) else it
            }
        }
        cvId
    }

    override suspend fun loadSuggestions(cvId: String): AppResult<CvSuggestionSet> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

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

    override suspend fun decideSuggestion(
        cvId: String,
        suggestionId: String,
        decision: CvSuggestionDecision
    ): AppResult<CvSuggestionSet> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        val current = suggestions[cvId].orEmpty()
        if (current.none { it.id == suggestionId }) {
            throw TransportFailure(TransportError.NotFound())
        }
        val value = when (decision) {
            CvSuggestionDecision.ACCEPTED -> DECISION_ACCEPTED
            CvSuggestionDecision.REJECTED -> DECISION_REJECTED
            CvSuggestionDecision.PENDING -> DECISION_PENDING
        }
        suggestions = suggestions + (
            cvId to current.map {
                if (it.id == suggestionId) it.copy(decision = value) else it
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

    override suspend fun editSuggestion(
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

    override suspend fun confirmReview(cvId: String): AppResult<Int> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()

        // التأكيد بيطبّق المقبول بس؛ العناصر اللي لسه معلّقة بتفضل في السيرة
        // من غير ما تتضاف، زي ما اللافتة في المستند بتوضّح.
        suggestions[cvId].orEmpty().count { it.decision == DECISION_ACCEPTED }
    }

    private fun failIfNeeded() {
        if (scenario == CvScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
    }

    private fun defaultFiles(): List<CvFileDto> = listOf(
        CvFileDto(
            id = CV_ACTIVE_ID,
            file_name = "CV_Sara_2026.pdf",
            size_kb = 214,
            uploaded_at = Iso8601.format(date(2026, Calendar.NOVEMBER, 20)),
            status = STATUS_ACTIVE
        ),
        CvFileDto(
            id = CV_UNPARSED_ID,
            file_name = "CV_Sara_Data.docx",
            size_kb = 96,
            uploaded_at = Iso8601.format(date(2026, Calendar.NOVEMBER, 12)),
            status = STATUS_UNPARSED
        )
    )

    private fun defaultSuggestions(): Map<String, List<CvSuggestionDto>> =
        mapOf(CV_ACTIVE_ID to defaultSuggestionDtos())

    private fun defaultSuggestionDtos(): List<CvSuggestionDto> = listOf(
        CvSuggestionDto(
            id = "sug-sql",
            type = "skill",
            title = "SQL",
            detail = null,
            decision = DECISION_PENDING
        ),
        CvSuggestionDto(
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
        ),
        CvSuggestionDto(
            id = "sug-gcert",
            type = "certification",
            title = "Google Data Analytics",
            detail = "CERTIFICATION",
            decision = DECISION_PENDING,
            field_title = "Google Data Analytics"
        ),
        CvSuggestionDto(
            id = "sug-python",
            type = "course",
            title = "Python for Data",
            detail = "COURSE",
            decision = DECISION_PENDING,
            field_title = "Python for Data"
        )
    )

    private fun date(year: Int, month: Int, day: Int): Long {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month)
        calendar.set(Calendar.DAY_OF_MONTH, day)
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    companion object {
        const val CV_ACTIVE_ID = "cv-sara-2026"
        const val CV_UNPARSED_ID = "cv-sara-data"

        private const val STATUS_ACTIVE = "active"
        private const val STATUS_UNPARSED = "unparsed"
        private const val DECISION_PENDING = "pending"
        private const val DECISION_ACCEPTED = "accepted"
        private const val DECISION_REJECTED = "rejected"
        private const val FIELDS_INVALID = "cv_fields_invalid"
    }
}
