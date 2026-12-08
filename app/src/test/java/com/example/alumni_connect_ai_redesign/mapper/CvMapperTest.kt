package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.CvMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvFileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CvSuggestionSetDto
import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل السيرة: الحالة ونوع الاقتراح وقراره — كل كود معروف، وأي كود تاني Parse. */
class CvMapperTest {

    private val feature = "CvMapper"

    @Test
    fun everyFileStatusMaps() {
        mapOf(
            "active" to CvFileStatus.ACTIVE,
            "unparsed" to CvFileStatus.UNPARSED
        ).forEach { (code, status) ->
            val file = CvMapper.toDomain(fileDto(status = code))
            TerminalReport.expectEquals("$feature/$code", status, file.status)
            TerminalReport.step(feature, "status = $code")
        }
    }

    @Test
    fun unknownFileStatusFailsToParse() {
        expectParse(feature, "unknown status") { CvMapper.toDomain(fileDto(status = "expired")) }
    }

    @Test
    fun everySuggestionTypeMaps() {
        mapOf(
            "skill" to CvSuggestionType.SKILL,
            "experience" to CvSuggestionType.EXPERIENCE,
            "certification" to CvSuggestionType.CERTIFICATION,
            "course" to CvSuggestionType.COURSE
        ).forEach { (code, type) ->
            val suggestion = CvMapper.toDomain(suggestionDto(type = code))
            TerminalReport.expectEquals("$feature/$code", type, suggestion.type)
            TerminalReport.step(feature, "suggestion type = $code")
        }
    }

    @Test
    fun unknownSuggestionTypeFailsToParse() {
        expectParse(feature, "unknown suggestion type") {
            CvMapper.toDomain(suggestionDto(type = "award"))
        }
    }

    @Test
    fun everyDecisionMaps() {
        mapOf(
            "pending" to CvSuggestionDecision.PENDING,
            "accepted" to CvSuggestionDecision.ACCEPTED,
            "rejected" to CvSuggestionDecision.REJECTED
        ).forEach { (code, decision) ->
            val suggestion = CvMapper.toDomain(suggestionDto(decision = code))
            TerminalReport.expectEquals("$feature/$code", decision, suggestion.decision)
            TerminalReport.step(feature, "decision = $code")
        }
    }

    @Test
    fun unknownDecisionFailsToParse() {
        expectParse(feature, "unknown decision") {
            CvMapper.toDomain(suggestionDto(decision = "maybe"))
        }
    }

    @Test
    fun setKeepsFileNameAndSuggestions() {
        val set = CvMapper.toDomain(
            CvSuggestionSetDto(
                cv_id = "cv-1",
                file_name = "cv.pdf",
                suggestions = listOf(suggestionDto(), suggestionDto(id = "sug-2"))
            )
        )
        TerminalReport.expectEquals(feature, "cv.pdf", set.fileName)
        TerminalReport.expectEquals(feature, 2, set.suggestions.size)
        TerminalReport.step(feature, "CvSuggestionSetDto -> CvSuggestionSet")
    }

    private fun fileDto(status: String) = CvFileDto(
        id = "cv-1",
        file_name = "cv.pdf",
        size_kb = 220,
        uploaded_at = Iso8601.format(1_767_600_000_000L),
        status = status
    )

    private fun suggestionDto(type: String = "skill", decision: String = "pending", id: String = "sug-1") =
        CvSuggestionDto(
            id = id,
            type = type,
            title = "Kotlin",
            detail = "مهارة من السيرة",
            decision = decision
        )
}
