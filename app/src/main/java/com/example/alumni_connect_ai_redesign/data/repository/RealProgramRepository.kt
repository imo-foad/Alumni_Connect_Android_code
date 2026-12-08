package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ProgramRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository

/**
 * البرامج (فرص TRAINING) وتسجيلاتها من Supabase المحلي.
 *
 * - `loadProgram(id)`: id = معرّف الفرصة. بنقرا الفرصة وتسجيل المستخدم فيها (لو فيه).
 *   لو مفيش تسجيل، الحالة بترجع CANCELLED ومعرّف التسجيل null (النموذج مفيهوش "غير مسجّل").
 * - `loadRegistration(id)`: id = معرّف صف `event_registrations`، مع سجل `event_registration_status_history`.
 * - الإلغاء: `rpc/cancel_event_registration` (بياخد معرّف الفرصة) وبعده قراءة التسجيل من جديد.
 */
class RealProgramRepository(
    private val gateway: BackendGateway,
    private val clock: AppClock
) : ProgramRepository {

    override suspend fun loadProgram(programId: String): AppResult<ProgramDetail> {
        if (!AppRows.isUuid(programId)) return notFound(PROGRAM_NOT_FOUND_CODE)
        val rows = when (
            val result = gateway.rows(
                "rest/v1/opportunities",
                mapOf(
                    "select" to ProgramRowMapper.PROGRAM_SELECT,
                    "id" to "eq.$programId",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound(PROGRAM_NOT_FOUND_CODE)
        val registrations = when (
            val result = gateway.rows(
                "rest/v1/event_registrations",
                mapOf("select" to "id,status", "opportunity_id" to "eq.$programId", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val registration = registrations.firstOrNull()
        val status = ProgramRowMapper.status(AppRows.text(registration, "status"))
        val program = ProgramRowMapper.program(row, status, nowMillis())
            ?: return notFound(PROGRAM_NOT_FOUND_CODE)
        return AppResult.Success(
            ProgramDetail(
                program = program,
                status = status ?: RegistrationStatus.CANCELLED,
                registrationId = if (status == null) null else AppRows.text(registration, "id")
            )
        )
    }

    override suspend fun loadRegistration(registrationId: String): AppResult<ProgramRegistration> {
        val row = when (val result = fetchRegistrationRow(registrationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val registration = ProgramRowMapper.registration(row, nowMillis())
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(registration)
    }

    override suspend fun cancelRegistration(registrationId: String): AppResult<ProgramRegistration> {
        val row = when (val result = fetchRegistrationRow(registrationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val opportunityId = AppRows.text(row, "opportunity_id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val cancelled = gateway.rpcRow("cancel_event_registration", mapOf("p_opportunity_id" to opportunityId))
        if (cancelled is AppResult.Failure) return cancelled
        return loadRegistration(registrationId)
    }

    private suspend fun fetchRegistrationRow(registrationId: String): AppResult<Map<String, Any?>> {
        if (!AppRows.isUuid(registrationId)) return notFound(REGISTRATION_NOT_FOUND_CODE)
        val rows = when (
            val result = gateway.rows(
                "rest/v1/event_registrations",
                mapOf(
                    "select" to ProgramRowMapper.REGISTRATION_SELECT,
                    "id" to "eq.$registrationId",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound(REGISTRATION_NOT_FOUND_CODE)
        return AppResult.Success(row)
    }

    private fun nowMillis(): Long = clock.nowEpochSeconds() * 1_000L

    private fun notFound(code: String): AppResult.Failure = AppResult.Failure(AppError.Validation(code = code))

    companion object {
        const val PROGRAM_NOT_FOUND_CODE = "program_not_found"
        const val REGISTRATION_NOT_FOUND_CODE = "registration_not_found"
    }
}
