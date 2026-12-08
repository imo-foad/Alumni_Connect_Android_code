package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobDraft
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobStatus
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository

/**
 * وظائف المنصة (٥٥) من Supabase.
 *
 * - القراءة: `get_admin_platform_jobs` (0048) وبيرجّع عدد المتقدمين الحقيقي،
 *   وبيعتمد على type='JOB' وcompany_id is null وليس is_sample.
 * - الكتابة: `create_admin_job` / `update_admin_job` / `publish_admin_job` /
 *   `close_admin_job`.
 * - `create_admin_job` بيطلب اسم شركة، وموديل المسودة فيه عنوان ووصف بس،
 *   فبنبعت اسم المنصة نفسه.
 */
class RealAdminPlatformJobRepository(
    private val gateway: BackendGateway
) : AdminPlatformJobRepository {

    override suspend fun loadJobs(): AppResult<List<PlatformJob>> = jobs(null)

    override suspend fun loadJob(jobId: String): AppResult<PlatformJob> {
        if (!AppRows.isUuid(jobId)) return AdminGate.notFound(JOB_NOT_FOUND_CODE)
        val rows = AdminGate.rows(gateway, LIST_RPC, linkedMapOf("p_opportunity_id" to jobId))
            .getOrReturn { return it }
        return rows.firstOrNull()?.let { toJob(it) }?.let { AppResult.Success(it) }
            ?: AdminGate.notFound(JOB_NOT_FOUND_CODE)
    }

    override suspend fun create(
        draft: PlatformJobDraft,
        publish: Boolean
    ): AppResult<PlatformJob> {
        val title = draft.title.trim()
        val description = draft.description.trim()
        if (title.isEmpty()) return AdminGate.invalid(TITLE_CODE)
        if (description.isEmpty()) return AdminGate.invalid(DESCRIPTION_CODE)
        val created = gateway.rpcRow(
            CREATE_RPC,
            linkedMapOf(
                "p_title" to title,
                "p_company_name" to PLATFORM_NAME,
                "p_description" to description
            )
        ).getOrReturn { return it }
        val id = AppRows.text(created, "id") ?: return AdminGate.notFound(JOB_NOT_FOUND_CODE)
        if (publish) {
            gateway.rpcRow(PUBLISH_RPC, linkedMapOf("p_opportunity_id" to id))
                .getOrReturn { return it }
        }
        return loadJob(id)
    }

    override suspend fun update(
        jobId: String,
        draft: PlatformJobDraft,
        publish: Boolean
    ): AppResult<PlatformJob> {
        if (!AppRows.isUuid(jobId)) return AdminGate.notFound(JOB_NOT_FOUND_CODE)
        val title = draft.title.trim()
        val description = draft.description.trim()
        if (title.isEmpty()) return AdminGate.invalid(TITLE_CODE)
        if (description.isEmpty()) return AdminGate.invalid(DESCRIPTION_CODE)
        gateway.rpcRow(
            UPDATE_RPC,
            linkedMapOf(
                "p_opportunity_id" to jobId,
                "p_title" to title,
                "p_company_name" to PLATFORM_NAME,
                "p_description" to description
            )
        ).getOrReturn { return it }
        if (publish) {
            gateway.rpcRow(PUBLISH_RPC, linkedMapOf("p_opportunity_id" to jobId))
                .getOrReturn { return it }
        }
        return loadJob(jobId)
    }

    override suspend fun close(jobId: String): AppResult<List<PlatformJob>> {
        if (!AppRows.isUuid(jobId)) return AdminGate.notFound(JOB_NOT_FOUND_CODE)
        gateway.rpcRow(CLOSE_RPC, linkedMapOf("p_opportunity_id" to jobId))
            .getOrReturn { return it }
        return jobs(null)
    }

    private suspend fun jobs(opportunityId: String?): AppResult<List<PlatformJob>> {
        val body = linkedMapOf<String, Any?>()
        if (opportunityId != null) body["p_opportunity_id"] = opportunityId
        val rows = AdminGate.rows(gateway, LIST_RPC, body).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { row -> toJob(row) })
    }

    private fun toJob(row: Map<String, Any?>): PlatformJob? {
        val id = AppRows.text(row, "id") ?: return null
        return PlatformJob(
            id = id,
            title = AppRows.text(row, "title").orEmpty(),
            description = AppRows.text(row, "description").orEmpty(),
            status = status(AppRows.text(row, "status")),
            applicantCount = (AppRows.number(row, "applicant_count") ?: 0L).toInt()
        )
    }

    private fun status(code: String?): PlatformJobStatus = when (code) {
        ACTIVE_STATUS -> PlatformJobStatus.PUBLISHED
        CLOSED_STATUS -> PlatformJobStatus.CLOSED
        else -> PlatformJobStatus.DRAFT
    }

    private companion object {
        const val LIST_RPC = "get_admin_platform_jobs"
        const val CREATE_RPC = "create_admin_job"
        const val UPDATE_RPC = "update_admin_job"
        const val PUBLISH_RPC = "publish_admin_job"
        const val CLOSE_RPC = "close_admin_job"
        const val PLATFORM_NAME = "Alumni Connect"
        const val ACTIVE_STATUS = "ACTIVE"
        const val CLOSED_STATUS = "CLOSED"
        const val TITLE_CODE = "JOB_TITLE_REQUIRED"
        const val DESCRIPTION_CODE = "JOB_DESCRIPTION_REQUIRED"
        const val JOB_NOT_FOUND_CODE = "OPPORTUNITY_NOT_FOUND"
    }
}
