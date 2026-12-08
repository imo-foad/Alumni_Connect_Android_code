package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.DeletionDecision
import com.example.alumni_connect_ai_redesign.domain.model.DeletionRequest

/** طلبات حذف الحساب (٥٦). القرار بملاحظة ٨-١٠٠٠ حرف، مش بيتراجع عنه بعد التنفيذ. */
interface AdminDeletionRepository {
    suspend fun loadRequests(): AppResult<List<DeletionRequest>>
    suspend fun decide(requestId: String, decision: DeletionDecision, note: String): AppResult<List<DeletionRequest>>
}
