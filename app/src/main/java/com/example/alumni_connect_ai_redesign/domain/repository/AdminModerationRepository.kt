package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.ModerationAction
import com.example.alumni_connect_ai_redesign.domain.model.ModerationLogEntry
import com.example.alumni_connect_ai_redesign.domain.model.ModerationReport

/**
 * الإشراف الاجتماعي (٥٤): الطابور والسجل. كل إجراء (إخفاء/إزالة/تجاهل) وكل استعادة
 * بسبب إلزامي، والرد هو القائمة المحدّثة.
 */
interface AdminModerationRepository {
    suspend fun loadQueue(): AppResult<List<ModerationReport>>
    suspend fun loadLog(): AppResult<List<ModerationLogEntry>>
    suspend fun act(reportId: String, action: ModerationAction, reason: String): AppResult<List<ModerationReport>>
    suspend fun restore(logEntryId: String, reason: String): AppResult<List<ModerationLogEntry>>
}
