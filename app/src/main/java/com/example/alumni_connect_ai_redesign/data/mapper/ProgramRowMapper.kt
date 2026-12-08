package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.Program
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEvent
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventBody
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/** فرصة TRAINING وتسجيلاتها لنماذج البرنامج. */
object ProgramRowMapper {

    const val PROGRAM_SELECT =
        "id,type,title,company_name,organizer_name,attendance_mode,location,start_at," +
            "deadline,end_at,capacity,registered_count,waitlist_enabled," +
            "opportunity_skills(skill_id,skills(canonical_name))"
    const val REGISTRATION_SELECT =
        "id,status,registered_at,opportunity_id," +
            "opportunities($PROGRAM_SELECT)," +
            "event_registration_status_history(new_status,changed_at)"

    fun status(raw: String?): RegistrationStatus? = when (raw) {
        "REGISTERED" -> RegistrationStatus.REGISTERED
        "WAITLISTED" -> RegistrationStatus.WAITLISTED
        "CANCELLED" -> RegistrationStatus.CANCELLED
        else -> null
    }

    /** null لو الصف مش TRAINING أو ناقص id/title. */
    fun program(
        opportunity: Map<String, Any?>?,
        registration: RegistrationStatus?,
        nowMillis: Long
    ): Program? {
        if (AppRows.text(opportunity, "type") != "TRAINING") return null
        val id = AppRows.text(opportunity, "id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val organization = AppRows.organization(opportunity)
        val location = AppRows.text(opportunity, "location")
        val (place, mode) = when (AppRows.text(opportunity, "attendance_mode")) {
            "ONLINE" -> "عن بُعد · Online" to "Online"
            "HYBRID" -> (if (location != null) "هجين · $location" else "هجين") to "Hybrid"
            else -> (location ?: "") to "Onsite"
        }
        val skills = AppRows.children(opportunity, "opportunity_skills").mapNotNull {
            AppRows.text(AppRows.child(it, "skills"), "canonical_name")
        }
        return Program(
            id = id,
            title = title,
            organizationName = organization,
            organizationShortName = organization,
            organizationInitial = AppRows.initial(organization),
            kind = ProgramKind.TRAINING,
            date = AppInstant(
                AppRows.millis(opportunity, "start_at")
                    ?: AppRows.millis(opportunity, "deadline")
                    ?: AppRows.millis(opportunity, "end_at")
                    ?: nowMillis
            ),
            place = place,
            modeShort = mode,
            seatsNote = seatsNote(opportunity),
            seatsConfirmed = registration == RegistrationStatus.REGISTERED,
            skills = skills
        )
    }

    fun registration(row: Map<String, Any?>, nowMillis: Long): ProgramRegistration? {
        val id = AppRows.text(row, "id") ?: return null
        val current = status(AppRows.text(row, "status")) ?: return null
        val program = program(AppRows.child(row, "opportunities"), current, nowMillis) ?: return null
        val events = AppRows.children(row, "event_registration_status_history").mapNotNull { entry ->
            val at = AppRows.millis(entry, "changed_at") ?: return@mapNotNull null
            event(status(AppRows.text(entry, "new_status")), at)
        }.sortedBy { it.at.epochMillis }
        val registeredAt = AppRows.millis(row, "registered_at") ?: nowMillis
        return ProgramRegistration(
            id = id,
            program = program,
            status = current,
            events = events.ifEmpty { listOfNotNull(event(current, registeredAt)) },
            canCancel = current != RegistrationStatus.CANCELLED
        )
    }

    private fun event(status: RegistrationStatus?, at: Long): RegistrationEvent? = when (status) {
        RegistrationStatus.REGISTERED -> RegistrationEvent(
            RegistrationEventTitle.CONFIRMED, RegistrationEventBody.SEAT_RESERVED, AppInstant(at)
        )
        RegistrationStatus.WAITLISTED -> RegistrationEvent(
            RegistrationEventTitle.WAITLISTED, RegistrationEventBody.AWAITING_CONFIRMATION, AppInstant(at)
        )
        RegistrationStatus.CANCELLED -> RegistrationEvent(
            RegistrationEventTitle.CANCELLED, RegistrationEventBody.CANCELLED_BY_USER, AppInstant(at)
        )
        null -> null
    }

    private fun seatsNote(opportunity: Map<String, Any?>?): String {
        val capacity = AppRows.number(opportunity, "capacity") ?: return "المقاعد مفتوحة"
        val taken = AppRows.number(opportunity, "registered_count") ?: 0L
        if (taken >= capacity) {
            return if (AppRows.flag(opportunity, "waitlist_enabled") == true) {
                "مكتملة · قائمة الانتظار متاحة"
            } else {
                "مكتملة"
            }
        }
        return "متاح " + (capacity - taken) + " من " + capacity + " مقعد"
    }
}
