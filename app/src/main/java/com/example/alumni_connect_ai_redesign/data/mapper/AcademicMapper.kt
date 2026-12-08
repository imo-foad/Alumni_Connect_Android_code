package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicRecordDto
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack

/** التحويل من شكل الشبكة للمعلومات الأكاديمية (الإطار ٣٤). */
object AcademicMapper {

    fun toDomain(dto: AcademicRecordDto): AcademicRecord = AcademicRecord(
        department = dto.department,
        major = dto.major,
        track = when (dto.track) {
            "scientific" -> AcademicTrack.SCIENTIFIC
            "literary" -> AcademicTrack.LITERARY
            else -> throw TransportFailure(TransportError.Parse)
        },
        level = when (dto.level) {
            "first" -> AcademicLevel.FIRST
            "second" -> AcademicLevel.SECOND
            "third" -> AcademicLevel.THIRD
            "fourth" -> AcademicLevel.FOURTH
            else -> throw TransportFailure(TransportError.Parse)
        },
        gpa = dto.gpa,
        gpaScale = dto.gpa_scale
    )
}
