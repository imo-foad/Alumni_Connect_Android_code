package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport
import com.example.alumni_connect_ai_redesign.domain.model.ReportTarget
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import java.util.concurrent.ConcurrentHashMap

/**
 * الإشراف الاجتماعي (٥٤) من Supabase.
 *
 * - الطابور: `get_social_moderation_queue` (OPEN)، وعدد البلاغات على نفس المحتوى
 *   بنعدّه من صفوف الطابور نفسها (نفس target_id).
 * - السجل: `get_admin_social_moderation_log` (0048) وبيرجّع نوع الهدف ومعرّفه
 *   وحالة المحتوى، فالاستعادة بقت ممكنة.
 * - الاستعادة: `restore_social_content` بتحتاج نوع الهدف ومعرّفه، والواجهة بتبعت
 *   معرّف سطر السجل بس، فبنحفظ الخريطة من آخر قراءة للسجل.
 */
class RealAdminModerationRepository(
    private val gateway: BackendGateway
) : AdminModerationRepository {

    /** معرّف سطر السجل → نوع الهدف ومعرّفه، عشان زرار الاستعادة يشتغل. */
    private val logTargets = ConcurrentHashMap<String, ModerationTarget>()

    override suspend fun loadQueue(): AppResult<List<ModerationReport>> = queue()

    override suspend fun loadLog(): AppResult<List<ModerationLogEntry>> {
        val rows = AdminGate.rows(gateway, LOG_RPC, linkedMapOf("p_limit" to QUEUE_LIMIT))
            .getOrReturn { return it }
        val out = ArrayList<ModerationLogEntry>(rows.size)
        rows.forEach { row ->
            val id = AppRows.text(row, "event_id") ?: return@forEach
            val targetType = AppRows.text(row, "target_type").orEmpty()
            val targetId = AppRows.text(row, "target_id").orEmpty()
            if (targetId.isNotEmpty()) {
                logTargets[id] = ModerationTarget(targetType, targetId)
            }
            out.add(
                ModerationLogEntry(
                    id = id,
                    action = action(AppRows.text(row, "action")),
                    target = AdminGate.reportTarget(targetType),
                    reason = AppRows.text(row, "reason").orEmpty(),
                    atMillis = AppRows.millis(row, "occurred_at") ?: 0L,
                    canRestore = AppRows.text(row, "content_moderation_status") == HIDDEN_STATUS
                )
            )
        }
        return AppResult.Success(out)
    }

    override suspend fun act(
        reportId: String,
        action: ModerationAction,
        reason: String
    ): AppResult<List<ModerationReport>> {
        if (!AppRows.isUuid(reportId)) return AdminGate.notFound(REPORT_NOT_FOUND_CODE)
        val note = AdminGate.reason(reason, AdminReasonLimits.MODERATION_MIN)
            ?: return AdminGate.invalid(REASON_CODE)
        AdminGate.rows(
            gateway,
            ACT_RPC,
            linkedMapOf(
                "p_report_id" to reportId,
                "p_action" to actionCode(action),
                "p_reason" to note
            )
        ).getOrReturn { return it }
        return queue()
    }

    override suspend fun restore(
        logEntryId: String,
        reason: String
    ): AppResult<List<ModerationLogEntry>> {
        val target = logTargets[logEntryId]
            ?: return AdminGate.notFound(LOG_ENTRY_NOT_FOUND_CODE)
        val note = AdminGate.reason(reason, AdminReasonLimits.MODERATION_MIN)
            ?: return AdminGate.invalid(REASON_CODE)
        gateway.rpcJson(
            RESTORE_RPC,
            linkedMapOf(
                "p_target_type" to target.type.uppercase(),
                "p_target_id" to target.id,
                "p_reason" to note
            )
        ).getOrReturn { return it }
        return loadLog()
    }

    private suspend fun queue(): AppResult<List<ModerationReport>> {
        val rows = AdminGate.rows(
            gateway,
            QUEUE_RPC,
            linkedMapOf("p_status" to OPEN_STATUS, "p_limit" to QUEUE_LIMIT)
        ).getOrReturn { return it }
        val perTarget = HashMap<String, Int>()
        rows.forEach { row ->
            val targetId = AppRows.text(row, "target_id").orEmpty()
            perTarget[targetId] = (perTarget[targetId] ?: 0) + 1
        }
        val reports = ArrayList<ModerationReport>(rows.size)
        rows.forEach { row ->
            val id = AppRows.text(row, "report_id") ?: return@forEach
            val targetId = AppRows.text(row, "target_id").orEmpty()
            reports.add(
                ModerationReport(
                    id = id,
                    reason = AdminGate.reportReason(AppRows.text(row, "category")),
                    target = AdminGate.reportTarget(AppRows.text(row, "target_type")),
                    reportCount = perTarget[targetId] ?: 1,
                    ageHours = AdminGate.ageHours(AppRows.millis(row, "created_at")),
                    excerpt = AdminGate.excerpt(
                        AppRows.text(row, "content") ?: AppRows.text(row, "details")
                    )
                )
            )
        }
        return AppResult.Success(reports)
    }

    private fun action(code: String?): ModerationAction = when (code) {
        REMOVE_ACTION -> ModerationAction.REMOVE
        DISMISS_ACTION -> ModerationAction.DISMISS
        else -> ModerationAction.HIDE
    }

    private fun actionCode(action: ModerationAction): String = when (action) {
        ModerationAction.HIDE -> HIDE_UPPER
        ModerationAction.REMOVE -> REMOVE_UPPER
        ModerationAction.DISMISS -> DISMISS_UPPER
    }

    private data class ModerationTarget(val type: String, val id: String)

    private companion object {
        const val QUEUE_RPC = "get_social_moderation_queue"
        const val LOG_RPC = "get_admin_social_moderation_log"
        const val ACT_RPC = "moderate_social_report"
        const val RESTORE_RPC = "restore_social_content"
        const val OPEN_STATUS = "OPEN"
        const val HIDDEN_STATUS = "HIDDEN"
        const val HIDE_ACTION = "hide"
        const val REMOVE_ACTION = "remove"
        const val DISMISS_ACTION = "dismiss"
        const val HIDE_UPPER = "HIDE"
        const val REMOVE_UPPER = "REMOVE"
        const val DISMISS_UPPER = "DISMISS"
        const val REPORT_NOT_FOUND_CODE = "SOCIAL_REPORT_NOT_FOUND"
        const val LOG_ENTRY_NOT_FOUND_CODE = "SOCIAL_MODERATION_EVENT_NOT_FOUND"
        const val REASON_CODE = "ADMIN_REASON_INVALID"
        const val QUEUE_LIMIT = 50
    }
}
