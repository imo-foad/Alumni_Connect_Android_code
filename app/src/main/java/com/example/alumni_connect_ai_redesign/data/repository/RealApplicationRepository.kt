package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ApplicationRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository

/**
 * التقديم من Supabase المحلي.
 *
 * - JOB وINTERNSHIP: `rpc/apply_for_job` ثم قراءة الطلب بسجل حالاته. السحب `rpc/withdraw_application`.
 * - TRAINING: شاشة التقديم هي نفسها، فالإرسال بيعمل `rpc/register_for_event` والإلغاء
 *   `rpc/cancel_event_registration`. التسجيل بيتعرض كطلب (معرّفه هو معرّف التسجيل).
 * - السير: `cv_documents` (الأحدث الأول). الباك إند بيقبل بس سيرة نشطة ومملوكة للمستخدم.
 * - أكواد الأخطاء (CV_REQUIRED، NOT_ELIGIBLE، ALREADY_APPLIED...) بتطلع في `AppError.code`.
 */
class RealApplicationRepository(
    private val gateway: BackendGateway
) : ApplicationRepository {

    override suspend fun loadTarget(opportunityId: String): AppResult<ApplicationTarget> {
        val row = when (val result = fetchTargetRow(opportunityId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val target = ApplicationRowMapper.target(row) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(target)
    }

    override suspend fun loadCvLibrary(): AppResult<List<CvDocument>> {
        val rows = when (
            val result = gateway.rows(
                CV_PATH,
                mapOf("select" to ApplicationRowMapper.CV_SELECT, "order" to "uploaded_at.desc")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val documents = rows.map { ApplicationRowMapper.cv(it) ?: return AppResult.Failure(AppError.MalformedResponse) }
        return AppResult.Success(documents)
    }

    override suspend fun submit(draft: ApplicationDraft): AppResult<Application> {
        val row = when (val result = fetchTargetRow(draft.opportunityId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val kind = ApplicationRowMapper.kind(AppRows.text(row, "type"))
            ?: return AppResult.Failure(AppError.Validation(code = "NOT_APPLICATION_OPPORTUNITY"))
        val created = if (kind == OpportunityKind.PROGRAM) {
            gateway.rpcRow("register_for_event", mapOf("p_opportunity_id" to draft.opportunityId))
        } else {
            val body = linkedMapOf<String, Any?>("p_opportunity_id" to draft.opportunityId)
            if (draft.cvDocumentId != null) body["p_cv_document_id"] = draft.cvDocumentId
            if (draft.note.isNotBlank()) body["p_note"] = draft.note
            gateway.rpcRow("apply_for_job", body)
        }
        val createdRow = when (created) {
            is AppResult.Failure -> return created
            is AppResult.Success -> created.value
        }
        val id = AppRows.text(createdRow, "id") ?: return AppResult.Failure(AppError.MalformedResponse)
        return loadApplication(id)
    }

    override suspend fun loadApplication(applicationId: String): AppResult<Application> {
        val found = when (val result = locate(applicationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val application = when (found) {
            is Located.Applied -> ApplicationRowMapper.application(found.row)
            is Located.Registered -> ApplicationRowMapper.registration(found.row)
        } ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(application)
    }

    override suspend fun withdraw(applicationId: String): AppResult<Application> {
        val found = when (val result = locate(applicationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val done = when (found) {
            is Located.Applied ->
                gateway.rpcRow("withdraw_application", mapOf("p_application_id" to applicationId))
            is Located.Registered -> {
                val opportunityId = AppRows.text(found.row, "opportunity_id")
                    ?: return AppResult.Failure(AppError.MalformedResponse)
                gateway.rpcRow("cancel_event_registration", mapOf("p_opportunity_id" to opportunityId))
            }
        }
        if (done is AppResult.Failure) return done
        return loadApplication(applicationId)
    }

    private suspend fun fetchTargetRow(opportunityId: String): AppResult<Map<String, Any?>> {
        if (!AppRows.isUuid(opportunityId)) return notFound(OPPORTUNITY_NOT_FOUND_CODE)
        val rows = when (
            val result = gateway.rows(
                OPPORTUNITIES_PATH,
                mapOf(
                    "select" to ApplicationRowMapper.TARGET_SELECT,
                    "id" to "eq.$opportunityId",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound(OPPORTUNITY_NOT_FOUND_CODE)
        return AppResult.Success(row)
    }

    /** الطلب بالمعرّف: جدول applications أول، وبعده event_registrations. */
    private suspend fun locate(id: String): AppResult<Located> {
        if (!AppRows.isUuid(id)) return notFound(APPLICATION_NOT_FOUND_CODE)
        val applications = when (
            val result = gateway.rows(
                APPLICATIONS_PATH,
                mapOf("select" to ApplicationRowMapper.APPLICATION_SELECT, "id" to "eq.$id", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        applications.firstOrNull()?.let { return AppResult.Success(Located.Applied(it)) }
        val registrations = when (
            val result = gateway.rows(
                REGISTRATIONS_PATH,
                mapOf("select" to ApplicationRowMapper.REGISTRATION_SELECT, "id" to "eq.$id", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        registrations.firstOrNull()?.let { return AppResult.Success(Located.Registered(it)) }
        return notFound(APPLICATION_NOT_FOUND_CODE)
    }

    internal sealed interface Located {
        data class Applied(val row: Map<String, Any?>) : Located
        data class Registered(val row: Map<String, Any?>) : Located
    }

    private fun notFound(code: String): AppResult.Failure = AppResult.Failure(AppError.Validation(code = code))

    companion object {
        const val OPPORTUNITY_NOT_FOUND_CODE = "opportunity_not_found"
        const val APPLICATION_NOT_FOUND_CODE = "application_not_found"
        private const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        private const val APPLICATIONS_PATH = "rest/v1/applications"
        private const val REGISTRATIONS_PATH = "rest/v1/event_registrations"
        private const val CV_PATH = "rest/v1/cv_documents"
    }
}
