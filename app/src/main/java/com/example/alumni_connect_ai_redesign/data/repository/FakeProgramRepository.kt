package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.ProgramMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProgramDetailDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProgramDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RegistrationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RegistrationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: مسجّل ومقعدك محجوز (الإطاران ١٥ و١٧).
 * - [WAITLISTED]: قائمة انتظار (الإطاران ١٦ و١٨).
 * - [ERROR]: فشل شبكة — بيرمي [TransportFailure] وبيتحوّل لـ `AppError.NoInternet`.
 */
enum class ProgramScenario { DEFAULT, WAITLISTED, ERROR }

/**
 * تنفيذ مؤقت للبرامج والتسجيلات.
 *
 * بيمشي على نفس مسار الباك إند الحقيقي بالظبط: بيبني DTOs بأسماء حقول الشبكة
 * وتواريخ ISO-8601، وبيرجّعها للـ mapper، والـ mapper هو اللي بيطلع الدومين.
 * كده طبقة التحويل موجودة ومُجرَّبة من أول يوم، ولما يتحوّل لـ Supabase
 * بيتغيّر مصدر الـ DTO بس — الشاشات والـ ViewModel ما بتتغيّرش.
 */
class FakeProgramRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 500L,
    private val scenario: ProgramScenario = ProgramScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ProgramRepository {

    override suspend fun loadProgram(programId: String): AppResult<ProgramDetail> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        ProgramMapper.toDomain(programDetailDto(programId))
    }

    override suspend fun loadRegistration(registrationId: String): AppResult<ProgramRegistration> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()
            ProgramMapper.toDomain(registrationDto(registrationId))
        }

    override suspend fun cancelRegistration(registrationId: String): AppResult<ProgramRegistration> =
        apiCall(dispatchers) {
            delay(latencyMillis)
            failIfNeeded()

            val current = registrationDto(registrationId)
            if (!current.can_cancel) {
                throw TransportFailure(
                    TransportError.Validation(code = CANCEL_NOT_ALLOWED_CODE)
                )
            }

            // الباك إند بيرجّع التسجيل بعد التغيير مع الحدث الجديد — والواجهة
            // بتتحدّث من الرد نفسه، مش بتخمّن الحالة الجديدة.
            ProgramMapper.toDomain(
                current.copy(
                    status = STATUS_CANCELLED,
                    can_cancel = false,
                    events = current.events + RegistrationEventDto(
                        title = EVENT_TITLE_CANCELLED,
                        body = EVENT_BODY_CANCELLED,
                        at = Iso8601.format(now())
                    )
                )
            )
        }

    private fun failIfNeeded() {
        if (scenario == ProgramScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
    }

    private fun statusValue(): String =
        if (scenario == ProgramScenario.WAITLISTED) STATUS_WAITLISTED else STATUS_REGISTERED

    private fun programDto(programId: String): ProgramDto = ProgramDto(
        id = programId,
        title = "Python لتحليل البيانات",
        organization_name = "أكاديمية تدريب",
        organization_short_name = "أكاديمية تجريبية",
        organization_initial = "P",
        kind = KIND_TRAINING,
        starts_at = Iso8601.format(date(2027, Calendar.JANUARY, 5)),
        place = "عن بُعد · Online",
        mode_short = "Online",
        seats_note = if (scenario == ProgramScenario.WAITLISTED) SEATS_FULL else SEATS_ELIGIBLE,
        seats_confirmed = scenario != ProgramScenario.WAITLISTED,
        skills = listOf("Python", "Data Analysis")
    )

    private fun programDetailDto(programId: String): ProgramDetailDto = ProgramDetailDto(
        program = programDto(programId),
        registration_status = statusValue(),
        registration_id = REGISTRATION_ID
    )

    private fun registrationDto(registrationId: String): RegistrationDto {
        val registered = statusValue() == STATUS_REGISTERED
        return RegistrationDto(
            id = registrationId,
            program = programDto(PROGRAM_ID),
            status = statusValue(),
            can_cancel = true,
            events = listOf(
                RegistrationEventDto(
                    title = if (registered) EVENT_TITLE_CONFIRMED else EVENT_TITLE_WAITLISTED,
                    body = if (registered) EVENT_BODY_SEAT_RESERVED else EVENT_BODY_AWAITING,
                    at = Iso8601.format(confirmedAt())
                )
            )
        )
    }

    private fun date(year: Int, month: Int, day: Int): Long {
        val calendar = utcCalendar()
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month)
        calendar.set(Calendar.DAY_OF_MONTH, day)
        calendar.set(Calendar.HOUR_OF_DAY, 9)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    /** وقت التسجيل زي المستند: 25 NOV 2026 · 5:02 PM. */
    private fun confirmedAt(): Long {
        val calendar = utcCalendar()
        calendar.timeInMillis = now()
        calendar.set(Calendar.MONTH, Calendar.NOVEMBER)
        calendar.set(Calendar.DAY_OF_MONTH, 25)
        calendar.set(Calendar.HOUR_OF_DAY, 17)
        calendar.set(Calendar.MINUTE, 2)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun utcCalendar(): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("UTC"))

    companion object {
        const val PROGRAM_ID = "program-python-data"
        const val REGISTRATION_ID = "reg-python-data"

        /** نص المقاعد لما فيه مكان (الإطار ١٥). */
        const val SEATS_ELIGIBLE = "مستوفٍ شروط التسجيل"

        /** نص المقاعد لما المقاعد مكتملة (الإطار ١٦). */
        const val SEATS_FULL = "مكتملة · قائمة الانتظار متاحة"

        /** كود رفض الإلغاء لما مش مسموح. */
        const val CANCEL_NOT_ALLOWED_CODE = "cancel_not_allowed"

        private const val KIND_TRAINING = "training"
        private const val STATUS_REGISTERED = "registered"
        private const val STATUS_WAITLISTED = "waitlisted"
        private const val STATUS_CANCELLED = "cancelled"
        private const val EVENT_TITLE_CONFIRMED = "confirmed"
        private const val EVENT_TITLE_WAITLISTED = "waitlisted"
        private const val EVENT_TITLE_CANCELLED = "cancelled"
        private const val EVENT_BODY_SEAT_RESERVED = "seat_reserved"
        private const val EVENT_BODY_AWAITING = "awaiting_confirmation"
        private const val EVENT_BODY_CANCELLED = "cancelled_by_user"
    }
}
