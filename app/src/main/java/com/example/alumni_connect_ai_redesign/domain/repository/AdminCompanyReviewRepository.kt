package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.CompanyDecision
import com.example.alumni_connect_ai_redesign.domain.model.ReviewCompany

/** مراجعة الشركات (٥٢). القرار بيرجّع الطابور الباقي بعد القرار. السبب إلزامي. */
interface AdminCompanyReviewRepository {
    suspend fun loadQueue(): AppResult<List<ReviewCompany>>
    suspend fun decide(companyId: String, decision: CompanyDecision, reason: String): AppResult<List<ReviewCompany>>
}
