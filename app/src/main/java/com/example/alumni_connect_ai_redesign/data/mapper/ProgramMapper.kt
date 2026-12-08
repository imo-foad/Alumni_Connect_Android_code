package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProgramDetailDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProgramDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RegistrationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RegistrationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.Program
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEvent
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventBody
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/**
 * التحويل من شكل الشبكة ([ProgramDto] وأخواتها) للدومين.
 *
 * أي نص غير معروف (نوع برنامج أو حالة تسجيل) بيرمي [TransportFailure] بنوع
 * [TransportError.Parse] بدل ما يعدّي قيمة غلط للواجهة.
 */
object ProgramMapper {

    fun toDomain(dto: ProgramDto): Program = Program(
        id = dto.id,
        title = dto.title,
        organizationName = dto.organization_name,
        organizationShortName = dto.organization_short_name,
        organizationInitial = dto.organization_initial,
        kind = kind(dto.kind),
        date = AppInstant(Iso8601.parseMillis(dto.starts_at)),
        place = dto.place,
        modeShort = dto.mode_short,
        seatsNote = dto.seats_note,
        seatsConfirmed = dto.seats_confirmed,
        skills = dto.skills
    )

    fun toDomain(dto: ProgramDetailDto): ProgramDetail = ProgramDetail(
        program = toDomain(dto.program),
        status = status(dto.registration_status),
        registrationId = dto.registration_id
    )

    fun toDomain(dto: RegistrationDto): ProgramRegistration = ProgramRegistration(
        id = dto.id,
        program = toDomain(dto.program),
        status = status(dto.status),
        canCancel = dto.can_cancel,
        events = dto.events.map { toDomain(it) }
    )

    fun toDomain(dto: RegistrationEventDto): RegistrationEvent = RegistrationEvent(
        titleRes = eventTitle(dto.title),
        bodyRes = eventBody(dto.body),
        at = AppInstant(Iso8601.parseMillis(dto.at))
    )

    private fun kind(value: String): ProgramKind = when (value) {
        "training" -> ProgramKind.TRAINING
        "workshop" -> ProgramKind.WORKSHOP
        "course" -> ProgramKind.COURSE
        else -> throw TransportFailure(TransportError.Parse)
    }

    private fun status(value: String): RegistrationStatus = when (value) {
        "registered" -> RegistrationStatus.REGISTERED
        "waitlisted" -> RegistrationStatus.WAITLISTED
        "cancelled" -> RegistrationStatus.CANCELLED
        else -> throw TransportFailure(TransportError.Parse)
    }

    private fun eventTitle(value: String): RegistrationEventTitle = when (value) {
        "confirmed" -> RegistrationEventTitle.CONFIRMED
        "waitlisted" -> RegistrationEventTitle.WAITLISTED
        "cancelled" -> RegistrationEventTitle.CANCELLED
        else -> throw TransportFailure(TransportError.Parse)
    }

    private fun eventBody(value: String): RegistrationEventBody = when (value) {
        "seat_reserved" -> RegistrationEventBody.SEAT_RESERVED
        "awaiting_confirmation" -> RegistrationEventBody.AWAITING_CONFIRMATION
        "cancelled_by_user" -> RegistrationEventBody.CANCELLED_BY_USER
        else -> throw TransportFailure(TransportError.Parse)
    }
}
