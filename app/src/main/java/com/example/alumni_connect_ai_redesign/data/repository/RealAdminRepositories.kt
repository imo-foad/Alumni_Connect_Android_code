package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.AdminMapper
import com.example.alumni_connect_ai_redesign.data.mapper.CompanyMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.data.remote.dto.AdminGrantReceiptDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.DeletionRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.IdentityRequestDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ModerationLogEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ModerationReportDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.OwnershipReceiptDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.PlatformJobDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ReviewCompanyDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.VerificationEventDto
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantReceipt
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipReceipt
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipTransferDraft
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobDraft
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobStatus
import com.example.alumni_connect_ai_redesign.domain.model.ReportTarget
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany
import com.example.alumni_connect_ai_redesign.domain.model.AdminDashboard
import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository
import java.util.concurrent.ConcurrentHashMap

/**
 * تنفيذ مستودعات الإدارة على Supabase.
 *
 * كل قراءة إدارية تمر عبر RPC محمي في PostgreSQL؛ لا يقرأ التطبيق جداول
 * الطوابير الخاصة مباشرة، ولا يعتمد على إخفاء الشاشة كوسيلة لحماية البيانات.
 */
class RealAdminDashboardRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers
) : AdminDashboardRepository {

    override suspend fun loadDashboard(): AppResult<AdminDashboard> {
        val raw = gateway.rpcJson("get_admin_dashboard", emptyMap()).getOrReturn { return it }
        return apiCall(dispatchers) {
            val row = singleRow(raw)
            AdminDashboard(
                companiesToReview = requiredInt(row, "companies_to_review"),
                openReports = requiredInt(row, "open_reports"),
                deletionRequests = requiredInt(row, "deletion_requests"),
                platformJobs = requiredInt(row, "platform_jobs")
            )
        }
    }
}

class RealAdminCompanyReviewRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers
) : AdminCompanyReviewRepository {

    override suspend fun loadQueue(): AppResult<List<ReviewCompany>> {
        val raw = gateway.rpcJson(
            "get_admin_company_review_queue",
            mapOf("p_limit" to 100)
        ).getOrReturn { return it }

        return apiCall(dispatchers) {
            readRows(raw).map(::reviewCompany)
        }
    }

    override suspend fun decide(
        companyId: String,
        decision: CompanyDecision,
        reason: String
    ): AppResult<List<ReviewCompany>> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(companyId)
            requireAdminReason(reason, AdminReasonLimits.DECISION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        gateway.rpcJson(
            "review_company",
            mapOf(
                "p_company_id" to companyId.trim(),
                "p_decision" to when (decision) {
                    CompanyDecision.VERIFY -> "VERIFIED"
                    CompanyDecision.REJECT -> "REJECTED"
                    CompanyDecision.SUSPEND -> "SUSPENDED"
                },
                "p_note" to reason.trim()
            )
        ).getOrReturn { return it }

        return loadQueue()
    }
}

class RealAdminIdentityReviewRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers
) : AdminIdentityReviewRepository {

    override suspend fun loadQueue(): AppResult<List<IdentityRequest>> {
        val raw = gateway.rpcJson(
            "get_admin_identity_review_queue",
            mapOf("p_limit" to 100)
        ).getOrReturn { return it }

        return apiCall(dispatchers) {
            readRows(raw).map(::identityRequest)
        }
    }

    override suspend fun decide(
        requestId: String,
        decision: IdentityDecision,
        reason: String
    ): AppResult<List<IdentityRequest>> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(requestId)
            requireAdminReason(reason, AdminReasonLimits.DECISION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        gateway.rpcJson(
            "review_human_identity",
            mapOf(
                "p_identity_id" to requestId.trim(),
                "p_decision" to when (decision) {
                    IdentityDecision.APPROVE -> "VERIFIED"
                    IdentityDecision.REJECT -> "REVOKED"
                },
                "p_note" to reason.trim()
            )
        ).getOrReturn { return it }

        return loadQueue()
    }
}

private data class AdminModerationTargetRef(
    val type: ReportTarget,
    val targetId: String,
    val canRestore: Boolean
)

class RealAdminModerationRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers,
    private val clock: AppClock
) : AdminModerationRepository {

    private val logTargets = ConcurrentHashMap<String, AdminModerationTargetRef>()

    override suspend fun loadQueue(): AppResult<List<ModerationReport>> {
        val raw = gateway.rpcJson(
            "get_social_moderation_queue",
            mapOf("p_status" to "OPEN", "p_limit" to 100)
        ).getOrReturn { return it }

        return apiCall(dispatchers) {
            val rows = readRows(raw)
            val reportCounts = rows.groupingBy { row ->
                requiredText(row, "target_type") + ":" + requiredText(row, "target_id")
            }.eachCount()

            val nowMillis = clock.nowEpochSeconds() * MILLIS_PER_SECOND
            rows.map { row ->
                val createdAt = requiredMillis(row, "created_at")
                val ageHours = ((nowMillis - createdAt).coerceAtLeast(0L) / MILLIS_PER_HOUR)
                    .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val targetKey = requiredText(row, "target_type") + ":" + requiredText(row, "target_id")
                AdminMapper.toDomain(
                    ModerationReportDto(
                        id = requiredText(row, "report_id"),
                        reason = moderationReasonCode(requiredText(row, "category")),
                        target = requiredText(row, "target_type").lowercase(),
                        report_count = reportCounts[targetKey] ?: 1,
                        age_hours = ageHours,
                        excerpt = AppRows.text(row, "content")
                            ?: AppRows.text(row, "details")
                            ?: ""
                    )
                )
            }
        }
    }

    override suspend fun loadLog(): AppResult<List<ModerationLogEntry>> {
        val raw = gateway.rpcJson(
            "get_admin_social_moderation_log",
            mapOf("p_limit" to 100)
        ).getOrReturn { return it }

        return apiCall(dispatchers) {
            readRows(raw).map { row ->
                val id = requiredText(row, "event_id")
                val targetType = AdminMapper.target(requiredText(row, "target_type").lowercase())
                val targetId = requiredText(row, "target_id")
                val action = requiredText(row, "action").lowercase()
                val status = requiredText(row, "content_moderation_status").lowercase()
                val canRestore = action == "hide" && status == "hidden"
                logTargets[id] = AdminModerationTargetRef(targetType, targetId, canRestore)

                AdminMapper.toDomain(
                    ModerationLogEntryDto(
                        id = id,
                        action = action,
                        target = targetType.name.lowercase(),
                        reason = AppRows.text(row, "reason") ?: "",
                        at = requiredText(row, "occurred_at"),
                        can_restore = canRestore
                    )
                )
            }
        }
    }

    override suspend fun act(
        reportId: String,
        action: ModerationAction,
        reason: String
    ): AppResult<List<ModerationReport>> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(reportId)
            requireAdminReason(reason, AdminReasonLimits.MODERATION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        gateway.rpcJson(
            "moderate_social_report",
            mapOf(
                "p_report_id" to reportId.trim(),
                "p_action" to AdminMapper.fromAction(action).uppercase(),
                "p_reason" to reason.trim()
            )
        ).getOrReturn { return it }

        return loadQueue()
    }

    override suspend fun restore(
        logEntryId: String,
        reason: String
    ): AppResult<List<ModerationLogEntry>> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(logEntryId)
            requireAdminReason(reason, AdminReasonLimits.MODERATION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        var target = logTargets[logEntryId]
        if (target == null) {
            when (val loaded = loadLog()) {
                is AppResult.Failure -> return loaded
                is AppResult.Success -> target = logTargets[logEntryId]
            }
        }
        val reference = target
            ?: return AppResult.Failure(AppError.NotFound("SOCIAL_MODERATION_EVENT_NOT_FOUND"))
        if (!reference.canRestore) {
            return AppResult.Failure(AppError.Conflict("SOCIAL_CONTENT_ALREADY_VISIBLE"))
        }

        gateway.rpcJson(
            "restore_social_content",
            mapOf(
                "p_target_type" to reference.type.name,
                "p_target_id" to reference.targetId,
                "p_reason" to reason.trim()
            )
        ).getOrReturn { return it }

        return loadLog()
    }
}

class RealAdminPlatformJobRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers
) : AdminPlatformJobRepository {

    override suspend fun loadJobs(): AppResult<List<PlatformJob>> = queryJobs()

    override suspend fun loadJob(jobId: String): AppResult<PlatformJob> {
        val validation = apiCall(dispatchers) { requireAdminUuid(jobId) }
        if (validation is AppResult.Failure) return validation

        val rows = when (val result = queryJobs(jobId.trim())) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return rows.firstOrNull()?.let { AppResult.Success(it) }
            ?: AppResult.Failure(AppError.NotFound("OPPORTUNITY_NOT_FOUND"))
    }

    override suspend fun create(
        draft: PlatformJobDraft,
        publish: Boolean
    ): AppResult<PlatformJob> {
        val validation = validateDraft(draft)
        if (validation is AppResult.Failure) return validation

        val row = gateway.rpcRow(
            "create_admin_job",
            mapOf(
                "p_title" to draft.title.trim(),
                "p_company_name" to PLATFORM_COMPANY_NAME,
                "p_description" to draft.description.trim(),
                "p_location" to null,
                "p_attendance_mode" to "ONSITE",
                "p_deadline" to null,
                "p_employment_type" to "FULL_TIME",
                "p_experience_level" to "FRESH_GRADUATE"
            )
        ).getOrReturn { return it }

        val id = AppRows.text(row, "id")
            ?: return AppResult.Failure(AppError.MalformedResponse)

        if (publish) {
            gateway.rpcJson("publish_admin_job", mapOf("p_opportunity_id" to id))
                .getOrReturn { return it }
            return loadJob(id)
        }

        return apiCall(dispatchers) { platformJob(row) }
    }

    override suspend fun update(
        jobId: String,
        draft: PlatformJobDraft,
        publish: Boolean
    ): AppResult<PlatformJob> {
        val validation = validateDraft(draft)
        if (validation is AppResult.Failure) return validation
        val idValidation = apiCall(dispatchers) { requireAdminUuid(jobId) }
        if (idValidation is AppResult.Failure) return idValidation

        val current = when (val result = loadJob(jobId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (current.status != PlatformJobStatus.DRAFT) {
            return AppResult.Failure(AppError.Conflict("OPPORTUNITY_NOT_EDITABLE"))
        }

        gateway.rpcRow(
            "update_admin_job",
            mapOf(
                "p_opportunity_id" to jobId.trim(),
                "p_title" to draft.title.trim(),
                "p_company_name" to PLATFORM_COMPANY_NAME,
                "p_description" to draft.description.trim(),
                "p_location" to null,
                "p_attendance_mode" to "ONSITE",
                "p_deadline" to null
            )
        ).getOrReturn { return it }

        if (publish) {
            gateway.rpcJson("publish_admin_job", mapOf("p_opportunity_id" to jobId.trim()))
                .getOrReturn { return it }
        }
        return loadJob(jobId)
    }

    override suspend fun close(jobId: String): AppResult<List<PlatformJob>> {
        val validation = apiCall(dispatchers) { requireAdminUuid(jobId) }
        if (validation is AppResult.Failure) return validation
        val current = when (val result = loadJob(jobId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (current.status != PlatformJobStatus.PUBLISHED) {
            return AppResult.Failure(AppError.Conflict("OPPORTUNITY_NOT_OPEN"))
        }

        gateway.rpcRow(
            "close_admin_job",
            mapOf("p_opportunity_id" to jobId.trim())
        ).getOrReturn { return it }

        return loadJobs()
    }

    private suspend fun queryJobs(id: String? = null): AppResult<List<PlatformJob>> {
        val raw = gateway.rpcJson(
            "get_admin_platform_jobs",
            mapOf("p_opportunity_id" to id)
        ).getOrReturn { return it }

        return apiCall(dispatchers) { readRows(raw).map(::platformJob) }
    }

    private fun validateDraft(draft: PlatformJobDraft): AppResult.Failure? {
        val titleLength = draft.title.trim().length
        val descriptionLength = draft.description.trim().length
        return if (titleLength < 3 || descriptionLength < 10) {
            AppResult.Failure(AppError.Validation("INVALID_INPUT"))
        } else {
            null
        }
    }

    private fun platformJob(row: Map<String, Any?>): PlatformJob {
        val databaseStatus = requiredText(row, "status").uppercase()
        val status = when (databaseStatus) {
            "DRAFT" -> "draft"
            "ACTIVE" -> "published"
            "CLOSED" -> "closed"
            else -> malformed()
        }
        val applicantCount = AppRows.children(row, "applications")
            .sumOf { AppRows.number(it, "count")?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: 0 }

        return AdminMapper.toDomain(
            PlatformJobDto(
                id = requiredText(row, "id"),
                title = requiredText(row, "title"),
                description = requiredText(row, "description"),
                status = status,
                applicant_count = applicantCount
            )
        )
    }

    private companion object {
        const val PLATFORM_COMPANY_NAME = "Alumni Connect"
    }
}

class RealAdminDeletionRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers
) : AdminDeletionRepository {

    override suspend fun loadRequests(): AppResult<List<DeletionRequest>> {
        val raw = gateway.rpcJson(
            "get_account_deletion_queue",
            mapOf("p_status" to "REQUESTED", "p_limit" to 100)
        ).getOrReturn { return it }

        return apiCall(dispatchers) {
            readRows(raw).map { row ->
                AdminMapper.toDomain(
                    DeletionRequestDto(
                        id = requiredText(row, "request_id"),
                        requested_at = requiredText(row, "requested_at")
                    )
                )
            }
        }
    }

    override suspend fun decide(
        requestId: String,
        decision: DeletionDecision,
        note: String
    ): AppResult<List<DeletionRequest>> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(requestId)
            requireAdminReason(note, AdminReasonLimits.DELETION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        gateway.rpcJson(
            "review_account_deletion_request",
            mapOf(
                "p_request_id" to requestId.trim(),
                "p_decision" to when (decision) {
                    DeletionDecision.APPROVE -> "APPROVE"
                    DeletionDecision.REJECT -> "REJECT"
                },
                "p_note" to note.trim()
            )
        ).getOrReturn { return it }

        return loadRequests()
    }
}

class RealAdminPermissionRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers,
    private val clock: AppClock
) : AdminPermissionRepository {

    override suspend fun setAdmin(
        action: AdminGrantAction,
        userId: String,
        reason: String
    ): AppResult<AdminGrantReceipt> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(userId)
            requireAdminReason(reason, AdminReasonLimits.PERMISSION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        val result = gateway.rpcJson(
            "set_platform_admin_access",
            mapOf(
                "p_user_id" to userId.trim(),
                "p_is_active" to (action == AdminGrantAction.GRANT),
                "p_reason" to reason.trim()
            )
        ).getOrReturn { return it }

        if (result != true) return AppResult.Failure(AppError.MalformedResponse)

        val dto = AdminGrantReceiptDto(
            user_id = userId.trim().lowercase(),
            action = if (action == AdminGrantAction.GRANT) "grant" else "revoke",
            at = Iso8601.format(clock.nowEpochSeconds() * 1_000L)
        )
        return apiCall(dispatchers) { AdminMapper.toDomain(dto) }
    }
}

class RealAdminOwnershipRepository(
    private val gateway: BackendGateway,
    private val dispatchers: AppDispatchers,
    private val clock: AppClock
) : AdminOwnershipRepository {

    override suspend fun transfer(
        kind: OwnershipKind,
        draft: OwnershipTransferDraft
    ): AppResult<OwnershipReceipt> {
        val validation = apiCall(dispatchers) {
            requireAdminUuid(draft.companyId)
            requireAdminUuid(draft.newUserId)
            requireAdminReason(draft.reason, AdminReasonLimits.PERMISSION_MIN)
        }
        if (validation is AppResult.Failure) return validation

        val body = when (kind) {
            OwnershipKind.OWNER -> mapOf(
                "p_company_id" to draft.companyId.trim(),
                "p_new_owner_id" to draft.newUserId.trim(),
                "p_reason" to draft.reason.trim()
            )
            OwnershipKind.CREATOR -> mapOf(
                "p_company_id" to draft.companyId.trim(),
                "p_new_creator_id" to draft.newUserId.trim(),
                "p_reason" to draft.reason.trim()
            )
        }
        val function = when (kind) {
            OwnershipKind.OWNER -> "transfer_company_membership_ownership"
            OwnershipKind.CREATOR -> "transfer_company_creator_profile"
        }
        val result = gateway.rpcJson(function, body).getOrReturn { return it }
        if (result != true) {
            return AppResult.Failure(AppError.MalformedResponse)
        }

        val dto = OwnershipReceiptDto(
            company_id = draft.companyId.trim().lowercase(),
            kind = if (kind == OwnershipKind.OWNER) "owner" else "creator",
            new_user_id = draft.newUserId.trim().lowercase(),
            at = Iso8601.format(clock.nowEpochSeconds() * 1_000L)
        )
        return apiCall(dispatchers) { AdminMapper.toDomain(dto) }
    }
}

private fun reviewCompany(row: Map<String, Any?>): ReviewCompany {
    val history = AppRows.children(row, "history").map { event ->
        VerificationEventDto(
            kind = requiredText(event, "kind"),
            at = requiredText(event, "at")
        )
    }
    return AdminMapper.toDomain(
        ReviewCompanyDto(
            id = requiredText(row, "id"),
            name = requiredText(row, "name"),
            initial = requiredText(row, "initial"),
            creator_name = AppRows.text(row, "creator_name") ?: "",
            created_at = requiredText(row, "created_at"),
            verification = requiredText(row, "verification").lowercase(),
            history = history
        )
    )
}

private fun identityRequest(row: Map<String, Any?>): IdentityRequest {
    val year = AppRows.number(row, "graduation_year")
        ?.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }
        ?.toInt()

    return AdminMapper.toDomain(
        IdentityRequestDto(
            id = requiredText(row, "id"),
            kind = requiredText(row, "kind").lowercase(),
            department = AppRows.text(row, "department") ?: "",
            graduation_year = year,
            requested_at = requiredText(row, "requested_at"),
            masked_ref = AppRows.text(row, "masked_ref") ?: "••••"
        )
    )
}

private fun readRows(value: Any?): List<Map<String, Any?>> =
    AppRows.rows(value) ?: malformed()

private fun singleRow(value: Any?): Map<String, Any?> {
    val rows = AppRows.rows(value)
    if (rows != null) return rows.singleOrNull() ?: malformed()
    return com.example.alumni_connect_ai_redesign.core.json.MiniJson.asObject(value) ?: malformed()
}

private fun moderationReasonCode(value: String): String = when (value.uppercase()) {
    "SPAM" -> "spam"
    "HARASSMENT" -> "harassment"
    "HATE_OR_VIOLENCE", "THREATS", "SCAM", "PRIVACY", "INAPPROPRIATE", "OTHER" -> "other"
    else -> malformed()
}

private fun requiredText(row: Map<String, Any?>, key: String): String =
    AppRows.text(row, key) ?: malformed()

private fun requiredInt(row: Map<String, Any?>, key: String): Int =
    AppRows.number(row, key)
        ?.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }
        ?.toInt()
        ?: malformed()

private fun requiredMillis(row: Map<String, Any?>, key: String): Long =
    AppRows.millis(row, key) ?: PostgresTimestamp.parseMillis(AppRows.text(row, key)) ?: malformed()

private fun malformed(): Nothing = throw TransportFailure(TransportError.Parse)

private const val MILLIS_PER_SECOND = 1_000L
private const val MILLIS_PER_HOUR = 3_600_000L
