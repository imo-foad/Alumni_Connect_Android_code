package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.ProgramMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProgramDetailDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProgramDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RegistrationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RegistrationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventBody
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل البرنامج والتسجيل — أربع قوائم أكواد، وكل واحدة ليها فرع Parse. */
class ProgramMapperTest {

    private val feature = "ProgramMapper"

    @Test
    fun everyKindMaps() {
        mapOf(
            "training" to ProgramKind.TRAINING,
            "workshop" to ProgramKind.WORKSHOP,
            "course" to ProgramKind.COURSE
        ).forEach { (code, kind) ->
            TerminalReport.expectEquals("$feature/$code", kind, ProgramMapper.toDomain(programDto(kind = code)).kind)
            TerminalReport.step(feature, "kind = $code")
        }
    }

    @Test
    fun unknownKindFailsToParse() {
        expectParse(feature, "unknown kind") { ProgramMapper.toDomain(programDto(kind = "bootcamp")) }
    }

    @Test
    fun everyRegistrationStatusMaps() {
        mapOf(
            "registered" to RegistrationStatus.REGISTERED,
            "waitlisted" to RegistrationStatus.WAITLISTED,
            "cancelled" to RegistrationStatus.CANCELLED
        ).forEach { (code, status) ->
            val detail = ProgramMapper.toDomain(
                ProgramDetailDto(program = programDto(), registration_status = code, registration_id = "reg-1")
            )
            TerminalReport.expectEquals("$feature/$code", status, detail.status)
            TerminalReport.step(feature, "registration status = $code")
        }
    }

    @Test
    fun unknownRegistrationStatusFailsToParse() {
        expectParse(feature, "unknown registration status") {
            ProgramMapper.toDomain(
                ProgramDetailDto(program = programDto(), registration_status = "expired", registration_id = null)
            )
        }
    }

    @Test
    fun everyEventTitleAndBodyMap() {
        mapOf(
            "confirmed" to RegistrationEventTitle.CONFIRMED,
            "waitlisted" to RegistrationEventTitle.WAITLISTED,
            "cancelled" to RegistrationEventTitle.CANCELLED
        ).forEach { (code, title) ->
            val event = ProgramMapper.toDomain(eventDto(title = code, body = "seat_reserved"))
            TerminalReport.expectEquals("$feature/title $code", title, event.titleRes)
            TerminalReport.step(feature, "event title = $code")
        }

        mapOf(
            "seat_reserved" to RegistrationEventBody.SEAT_RESERVED,
            "awaiting_confirmation" to RegistrationEventBody.AWAITING_CONFIRMATION,
            "cancelled_by_user" to RegistrationEventBody.CANCELLED_BY_USER
        ).forEach { (code, body) ->
            val event = ProgramMapper.toDomain(eventDto(title = "confirmed", body = code))
            TerminalReport.expectEquals("$feature/body $code", body, event.bodyRes)
            TerminalReport.step(feature, "event body = $code")
        }
    }

    @Test
    fun unknownEventTitleAndBodyFailToParse() {
        expectParse(feature, "unknown event title") {
            ProgramMapper.toDomain(eventDto(title = "pending_review", body = "seat_reserved"))
        }
        expectParse(feature, "unknown event body") {
            ProgramMapper.toDomain(eventDto(title = "confirmed", body = "unknown_body"))
        }
    }

    @Test
    fun registrationKeepsEventsAndCancelFlag() {
        val registration = ProgramMapper.toDomain(
            RegistrationDto(
                id = "reg-1",
                program = programDto(),
                status = "registered",
                can_cancel = true,
                events = listOf(eventDto(title = "confirmed", body = "seat_reserved"))
            )
        )
        TerminalReport.expectEquals(feature, 1, registration.events.size)
        TerminalReport.expectTrue(feature, registration.canCancel, "can_cancel must map")
        TerminalReport.step(feature, "RegistrationDto -> ProgramRegistration")
    }

    private fun programDto(kind: String = "training") = ProgramDto(
        id = "prog-1",
        title = "Python لتحليل البيانات",
        organization_name = "أكاديمية تدريب",
        organization_short_name = "أكاديمية",
        organization_initial = "P",
        kind = kind,
        starts_at = Iso8601.format(1_767_600_000_000L),
        place = "عن بُعد",
        mode_short = "Online",
        seats_note = "١٢ مقعد متاح",
        seats_confirmed = true,
        skills = listOf("Python")
    )

    private fun eventDto(title: String, body: String) = RegistrationEventDto(
        title = title,
        body = body,
        at = Iso8601.format(1_767_600_000_000L)
    )
}
