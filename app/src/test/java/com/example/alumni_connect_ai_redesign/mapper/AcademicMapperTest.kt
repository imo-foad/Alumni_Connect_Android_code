package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.AcademicMapper
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicRecordDto
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** أكواد السجل الأكاديمي: كل كود معروف ليه قيمة، وأي كود تاني Parse. */
class AcademicMapperTest {

    private val feature = "AcademicMapper"

    @Test
    fun everyTrackCodeMaps() {
        val expected = mapOf(
            "scientific" to AcademicTrack.SCIENTIFIC,
            "literary" to AcademicTrack.LITERARY
        )
        expected.forEach { (code, track) ->
            val record = AcademicMapper.toDomain(dto(track = code))
            TerminalReport.expectEquals("$feature/$code", track, record.track)
            TerminalReport.step(feature, "track = $code")
        }
    }

    @Test
    fun everyLevelCodeMaps() {
        val expected = mapOf(
            "first" to AcademicLevel.FIRST,
            "second" to AcademicLevel.SECOND,
            "third" to AcademicLevel.THIRD,
            "fourth" to AcademicLevel.FOURTH
        )
        expected.forEach { (code, level) ->
            val record = AcademicMapper.toDomain(dto(level = code))
            TerminalReport.expectEquals("$feature/$code", level, record.level)
            TerminalReport.step(feature, "level = $code")
        }
    }

    @Test
    fun unknownTrackFailsToParse() {
        expectParse(feature, "unknown track") { AcademicMapper.toDomain(dto(track = "applied")) }
    }

    @Test
    fun unknownLevelFailsToParse() {
        expectParse(feature, "unknown level") { AcademicMapper.toDomain(dto(level = "fifth")) }
    }

    @Test
    fun numbersPassThrough() {
        val record = AcademicMapper.toDomain(dto())
        TerminalReport.expectEquals(feature, 3.62, record.gpa)
        TerminalReport.expectEquals(feature, 4.0, record.gpaScale)
        TerminalReport.step(feature, "gpa + scale")
    }

    private fun dto(track: String = "scientific", level: String = "fourth") = AcademicRecordDto(
        department = "نظم المعلومات",
        major = "نظم معلومات",
        track = track,
        level = level,
        gpa = 3.62,
        gpa_scale = 4.0
    )
}
