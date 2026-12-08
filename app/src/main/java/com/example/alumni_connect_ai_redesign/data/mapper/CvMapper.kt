package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvFileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionSetDto
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus
import com.example.alumni_connect_ai_redesign.domain.model.CvParseState
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestion
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType

/** التحويل من شكل الشبكة للسيرة واقتراحاتها. */
object CvMapper {

    fun toDomain(dto: CvFileDto): CvFile = CvFile(
        id = dto.id,
        fileName = dto.file_name,
        sizeKb = dto.size_kb,
        uploadedAt = AppInstant(Iso8601.parseMillis(dto.uploaded_at)),
        status = when (dto.status) {
            "active" -> CvFileStatus.ACTIVE
            "unparsed" -> CvFileStatus.UNPARSED
            else -> throw TransportFailure(TransportError.Parse)
        },
        parseState = when (dto.parse_state) {
            "PENDING" -> CvParseState.PENDING
            "PROCESSING" -> CvParseState.PROCESSING
            "DONE" -> CvParseState.DONE
            "FAILED" -> CvParseState.FAILED
            else -> if (dto.status == "active") CvParseState.DONE else CvParseState.PENDING
        },
        errorCode = dto.error_code
    )

    fun toDomain(dto: CvSuggestionSetDto): CvSuggestionSet = CvSuggestionSet(
        cvId = dto.cv_id,
        fileName = dto.file_name,
        suggestions = dto.suggestions.map { toDomain(it) }
    )

    fun toDomain(dto: CvSuggestionDto): CvSuggestion = CvSuggestion(
        id = dto.id,
        type = when (dto.type) {
            "skill" -> CvSuggestionType.SKILL
            "experience" -> CvSuggestionType.EXPERIENCE
            "certification" -> CvSuggestionType.CERTIFICATION
            "course" -> CvSuggestionType.COURSE
            else -> throw TransportFailure(TransportError.Parse)
        },
        title = dto.title,
        detail = dto.detail,
        fields = CvSuggestionFields(
            level = dto.level?.toLong()?.let(ProfileRowMapper::levelFromRow),
            title = dto.field_title,
            company = dto.company,
            startDate = dto.start_date,
            endDate = dto.end_date,
            isCurrent = dto.is_current ?: false,
            issuer = dto.issuer,
            issueDate = dto.issue_date
        ),
        decision = when (dto.decision) {
            "pending" -> CvSuggestionDecision.PENDING
            "accepted" -> CvSuggestionDecision.ACCEPTED
            "rejected" -> CvSuggestionDecision.REJECTED
            else -> throw TransportFailure(TransportError.Parse)
        }
    )
}
