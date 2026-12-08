package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.IdentityDecision
import com.example.alumni_connect_ai_redesign.domain.model.IdentityRequest

/** مراجعة الهويات التجريبية (٥٣). القرار بيرجّع الطابور الباقي. السبب إلزامي. */
interface AdminIdentityReviewRepository {
    suspend fun loadQueue(): AppResult<List<IdentityRequest>>
    suspend fun decide(requestId: String, decision: IdentityDecision, reason: String): AppResult<List<IdentityRequest>>
}
